package kr.co.tobenix.secureboard.web;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import kr.co.tobenix.crypto.cipher.ARIACipher;
import kr.co.tobenix.secureboard.model.AnalysisFileInfoModel;
import kr.co.tobenix.secureboard.model.AnalysisRequestModel;
import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.schedule.PipeLineWorker;
import kr.co.tobenix.secureboard.schedule.Schedule;
import kr.co.tobenix.secureboard.service.*;
import kr.co.tobenix.secureboard.util.CommonUtils;
import kr.co.tobenix.secureboard.util.CompressionUtil;
import kr.co.tobenix.secureboard.util.HttpClientUtil;
import kr.co.tobenix.secureboard.util.SecureBoardSAXParser;
import org.apache.commons.collections.ListUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.xml.parsers.SAXParserFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.*;

@RestController
public class PipeLineController {

    @Autowired
    PipeLineService pipeLineService;

    @Autowired
    AccountService accountService;

    @Autowired
    AnalysisRequestService analysisRequestService;

    @Autowired
    ConfigureService configureService;

    @Autowired
    AnalysisResultsDetailService analysisResultsDetailService;

    private String MANAGEMENT_WEBBASEDIR = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_WEBBASEDIR);

    private String MANAGEMENT_UNIXHASHDIR = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_UNIXHASHDIR);

    private String FORTIFY_SCA_COMMAND = PropVO.SERVER_FORTIFY_SCA_COMMAND;
    private String FORTIFY_SCA_CLASSPATH = PropVO.SERVER_FORTIFY_SCA_CLASSPATH;
    private String FORTIFY_REPORT_COMMAND = PropVO.SERVER_FORTIFY_REPORT_COMMAND;
    private String FORTIFY_REPORT_TEMPLATE = PropVO.SERVER_FORTIFY_REPORT_TEMPLATE;
    private String FORTIFY_REPORT_SIMPLE_TEMPLATE = PropVO.SERVER_FORTIFY_REPORT_SIMPLE_TEMPLATE;

    final String[] PERMISSION_FILE_EXT_ARR = {"TXT"};


    private static final Logger logger = Logger.getLogger(PipeLineController.class);

    @RequestMapping(value="/PipeLineAnalysis",method = RequestMethod.POST)
    public JSONObject pipeLineAnalysis(MultipartHttpServletRequest req, @RequestParam HashMap<String , Object> params, @RequestParam("file") MultipartFile[] file) throws IOException {

        // 리턴객체 생성
        JSONObject jObj = new JSONObject();

        // 히스토리 기록 객체 생성
        String API_TYPE = "PipeLineAnalysis";
        String REQUEST_TEXT = "";
        String RESPONSE_TEXT = "";
        String RESULT = "";
        String REQUEST_DATE = CommonUtils.getNowTimeStamp();

        REQUEST_TEXT = "USER_ID : { " + ObjectUtils.toString(params.get("USER_ID")).trim() + " } ";
        REQUEST_TEXT += "SYSTEM_NO : { " + ObjectUtils.toString(params.get("PROJECT_NAME")).trim() + " } ";
        REQUEST_TEXT += "FILE_COUNT : { " + file.length +" } ";
        REQUEST_TEXT += "FILE_NAME : { ";
        for(MultipartFile mfile : file){
            REQUEST_TEXT += mfile.getOriginalFilename();
        }
        REQUEST_TEXT += " } ";


        // 파라미터 검증
        boolean isWrongParams = pipeLineService.verifyParams(params);

        // 파라미터 비정상
        if(isWrongParams == false){
            jObj.put("code","9999");
            jObj.put("message","파라미터가 비정상적입니다.");
            jObj.put("params",params.toString());
            RESPONSE_TEXT = jObj.toString();
            RESULT = "9999";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
            return jObj;
        }

        // 분석요청 유저 LastLoginTime 갱신
        pipeLineService.updateUserLoginTime(params);


        // 파일 검증
        boolean isFileExist = isFileExist(file);

        // 파일 비정상
        if(isFileExist == false){
            jObj.put("code","9999");
            jObj.put("message","파일이 존재하지않거나 분석불가능한 확장자로만 이루어져있습니다.");
            jObj.put("params",params.toString());
            RESPONSE_TEXT = jObj.toString();
            RESULT = "9999";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
            return jObj;
        }

        // 분석여부체크
        boolean isAnalysis = pipeLineService.verifyAnalysis(file);

        // 취약점 존재여부 체크 , 기본값 0
        int isWeakness = 0;

        // 분석완료일경우
        if(isAnalysis == true){

            //취약점 없음 1 , 취약점 하나라도 존재 2
            isWeakness = pipeLineService.verifyWeakness(file);

        }

        // 취약점 없을경우
        if(isWeakness == 1){

            jObj.put("code","0000");
            jObj.put("message","취약점이 존재하지 않습니다.");
            jObj.put("params",params.toString());
            RESPONSE_TEXT = jObj.toString();
            RESULT = "0000";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
            return jObj;

        }

        // 취약점 있을경우
        if(isWeakness == 2){

            //실패
            jObj.put("code","9999");
            jObj.put("message","취약점이 존재하는 파일이 있습니다.");
            jObj.put("params",params.toString());
            RESPONSE_TEXT = jObj.toString();
            RESULT = "9999";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
            return jObj;

        }

        // 분석한적이 없는 파일이 존재하지만, 해당파일이 분석불가능하고, 나머지파일은 모두 취약점이 없을경우
        if(isAnalysis == false){

            int unAnalyizableFileCnt = 0;
            for(MultipartFile mFile : file){
                boolean isFileExt = CommonUtils.isFileExt(mFile.getOriginalFilename());
                if(isFileExt == false) { unAnalyizableFileCnt++; }
            }

            if(unAnalyizableFileCnt > 0){

                logger.info("분석불가능한 파일이 존재합니다.");
                logger.info("분석안한파일이 있을 경우 분석 진행 \n 분석안한 파일이 없을경우 0000 리턴");
                boolean isAnalyizableFileExist = pipeLineService.isAnalyizableFileExist(file);

                //
                if(isAnalyizableFileExist == false){
                    jObj.put("code","0000");
                    jObj.put("message","취약점이 존재하지 않습니다.");
                    jObj.put("params",params.toString());
                    RESPONSE_TEXT = jObj.toString();
                    RESULT = "0000";
                    saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
                    return jObj;
                }
            }
        }

        // 분석시작
        try {

            // 사용 변수 선언
            //String PROJECT_ID = ObjectUtils.toString(params.get("PROJECT_ID")).trim();
//            String PROJECT_ID = "24";                                // 하나은행 공통 PROJECT_ID
            String PROJECT_NAME = ObjectUtils.toString(params.get("PROJECT_NAME")).trim();
            String PROJECT_ID = getProjectIdByParams(PROJECT_NAME);
            String USER_ID = ObjectUtils.toString(params.get("USER_ID")).trim();
            insertProjectMemberBySystemNo(PROJECT_NAME,USER_ID);
            String SECUREBOARD_IP = PropVO.SECUREBOARD_MANAGEMENT_ADDRESS;
            String SECUREBOARD_PORT = PropVO.SECUREBOARD_MANAGEMENT_PORT;
            String SRID = ObjectUtils.toString(params.get("srid")).trim();
            String SR_TITLE = ObjectUtils.toString(params.get("srtitle")).trim();

            logger.info("PROJECT_ID : " + PROJECT_ID);
            logger.info("PROJECT_NAME : " + PROJECT_NAME);
            logger.info("USER_ID : " + USER_ID);
            logger.info("SECUREBOARD_IP : " + SECUREBOARD_IP);
            logger.info("SECUREBOARD_PORT : " + SECUREBOARD_PORT);
            logger.info("SRID : " + SRID);

            // http 통신객체 생성
            HttpClientUtil hcu = new HttpClientUtil();

            // FortifyID 생성 URL
            String POST_URL = "http://"+ SECUREBOARD_IP +":"+ SECUREBOARD_PORT +"/SecureBoard/PipeLine/createPipeFortifyID";

            String TITLE = SRID + SR_TITLE;
            if(SRID == null || SRID.isEmpty()){
                TITLE = "";
            }

            // http 통신 Date Transfer Object 생성
            HashMap<String, Object> httpParams = new HashMap<String, Object>();

            // Transfer Object params put
            httpParams.put("fortifyTitle", TITLE);
            httpParams.put("fortifyType", "0");
            httpParams.put("ID", USER_ID);
            httpParams.put("projectId", PROJECT_ID);

            logger.info("[" + PROJECT_ID + "] httpParams : " + httpParams);

            String FORTIFY_ID = "";
            String FORTIFY_USER_ID = "";

            try{
                // FortifyID 생성
                JSONObject resultJObj = hcu.sendPostForBatch(POST_URL, httpParams);

                FORTIFY_ID = ObjectUtils.toString(resultJObj.get("fortifyID")).trim();
                FORTIFY_USER_ID = ObjectUtils.toString(resultJObj.get("fortifyIDUser")).trim();

            }catch (Exception e){

                logger.error("[" + PROJECT_ID + "] " + e.getMessage());

            }

            logger.info("[" + PROJECT_ID + "] FORTIFY_ID : " + FORTIFY_ID);
            logger.info("[" + PROJECT_ID + "] FORTIFY_USER_ID : " + FORTIFY_USER_ID);

            // MultipartFile 저장

            String BASEDIR = PropVO.SECUREBOARD_MANAGEMENT_BASEDIR;
            File dir = new File(BASEDIR+"/PIPELINE/"+FORTIFY_ID);
            if(!dir.isDirectory()){
                dir.mkdirs();
            }
            for(MultipartFile mFile : file){

                String UUID = CommonUtils.getRandomString();
                File UUIDDir = new File(dir+"/"+UUID);
                UUIDDir.mkdirs();

                String fullPath = dir.getPath()+"/"+mFile.getOriginalFilename();

                byte[] fileData = mFile.getBytes();
                FileOutputStream fos = new FileOutputStream(fullPath);
                fos.write(fileData);

                if(fos != null){
                    fos.close();
                }

            }

            // 파일 검증
            ArrayList<File> fileList = new ArrayList<>();

            CommonUtils.findSubFiles(dir,fileList);

            // 압축파일이 없을 경우

            String sourceFileName = "";

            if( fileList.isEmpty() ){

                jObj.put("code","9999");
                jObj.put("message", "압축파일이 존재하지않습니다.");
                jObj.put("params",params.toString());
                return jObj;

            }else{

                //	리스트에서 중복 데이터 제거
                //	분석가능 파일만 다시 리스트에 남기기
                Iterator<File> fileListIter = fileList.iterator();
                while(fileListIter.hasNext()){

                    File f = fileListIter.next();
                    logger.info(ObjectUtils.toString(f).trim());

                }

                // 분석가능한 파일이 존재할경 우
                if(fileList.size() > 0) {

                    // zip파일 생성
                    sourceFileName = dir.getPath() + "/fortify" + CommonUtils.getNowBatchDate() + ".zip";

                    File zipfile = new File(sourceFileName);

                    CompressionUtil cu = new CompressionUtil();
                    boolean isCompress = cu.zip(fileList, zipfile, "UTF-8");

                    // 압축 실패할 경우
                    if(!isCompress){

                        jObj.put("code","9999");
                        jObj.put("message", "압축실패");
                        jObj.put("params",params.toString());
                        return jObj;


                    }

                }
                // 분석가능한 파일이 존재하지 않을 경우
                else{

                    jObj.put("code","9999");
                    jObj.put("message", "분석가능한 파일이 없습니다.");
                    jObj.put("params",params.toString());
                    return jObj;

                }

            }

            // 파일전송 시작

            POST_URL = "http://"+ SECUREBOARD_IP +":"+ SECUREBOARD_PORT +"/SecureBoard/AnalysisRequest/requestPipeLineAnalysisFileUpload";

            httpParams.clear();

            httpParams.put("finalFortifyID", FORTIFY_ID);
            httpParams.put("finalFortifyType", "0");
            httpParams.put("ID", USER_ID);
            httpParams.put("POSTFILE", sourceFileName);
            httpParams.put("projectId", PROJECT_ID);

            logger.info("[" + PROJECT_ID + "] httpParams : " + httpParams);

            // 쓰레드 분리

            PipeLineWorker worker = new PipeLineWorker();
            worker.setPOST_URL(POST_URL);
            worker.setHttpParams(httpParams);
            worker.start();

            // 파일전송 종료

            jObj.put("code","1111");
            jObj.put("message", "취약점 분석이 진행중입니다.");
            jObj.put("params",params.toString());
            jObj.put("analysisID",FORTIFY_ID);
            RESPONSE_TEXT = jObj.toString();
            RESULT = "1111";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);

        }catch(Exception e){

            logger.error(e.getMessage());

        }

        // 리턴

        logger.info("Analysis is now on process");

        return jObj;

    }


    private boolean isFileExist(MultipartFile[] file){

        boolean rValue = false;
        if(file.length != 0){
            rValue = true;
        }

        int unAnalyizableFileCnt = 0;
        for(MultipartFile mFile : file){
            boolean isFileExt = CommonUtils.isFileExt(mFile.getOriginalFilename());
            if(isFileExt == false) { unAnalyizableFileCnt++; }
        }

        if(unAnalyizableFileCnt == file.length){
            rValue = false;
        }

        return rValue;
    }


    @ResponseBody
    @RequestMapping(value="/PipeLine/createPipeFortifyID", method=RequestMethod.POST)
    public JSONObject createPipeFortifyID(
            HttpServletRequest req
            , @RequestParam HashMap<String, Object> params){

        //	빌드 아이디
        String B_BUILDID = CommonUtils.getRandomString();
        //	빌드 제목
        String B_TITLE = ObjectUtils.toString(params.get("fortifyTitle")).trim();
        //	빌드 타입(0:일반, 1:전수, 2:긴급)
        String B_BUILDTYPE = ObjectUtils.toString(params.get("fortifyType")).trim();
        //	ID
        String ID = ObjectUtils.toString(params.get("ID")).trim();

        logger.info("B_TITLE : " + B_TITLE);
        logger.info("B_BUILDTYPE : " + B_BUILDTYPE);
        logger.info("U_ID : " + ID);

        HashMap<String, Object> userInfo = accountService.getUserInfo(ID);
        String U_ID = ObjectUtils.toString(userInfo.get("UID")).trim();

        String PROJECT_ID = ObjectUtils.toString(params.get("projectId")).trim();
        logger.info("PROJECT_ID: " + PROJECT_ID);

        HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
        dbObjParams.clear();
        dbObjParams.put("B_BUILDID", B_BUILDID);
        dbObjParams.put("B_TITLE", B_TITLE);
        dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
        dbObjParams.put("U_ID", U_ID);
        dbObjParams.put("PROJECT_ID", PROJECT_ID);

        try {
            analysisRequestService.insertBuildID(dbObjParams);
        }catch (Exception ex)
        {
            logger.error(ex.getMessage());
        }

        dbObjParams.clear();
        dbObjParams.put("U_ID", U_ID);
        String fortifyIDUser = ObjectUtils.toString(analysisRequestService.selectUser(dbObjParams).get("NAME"));

        JSONObject jObj = new JSONObject();
        jObj.put("fortifyID", B_BUILDID);
        jObj.put("fortifyIDUser", fortifyIDUser);
        return jObj;
    }



    @RequestMapping(value="/PipeLineTestPage")
    public ModelAndView PipeLineTestPage(HttpServletRequest req){

        ModelAndView mov = new ModelAndView("admin/PipeLineTestPage");
        return mov;

    }

    public void saveLog(String API_TYPE,String REQUEST_TEXT,String RESPONSE_TEXT,String RESULT,String REQUEST_DATE){
        try {

            String RESPONSE_DATE = CommonUtils.getNowTimeStamp();


            Map<String, Object> apiRequestHistory = new HashMap<>();
            apiRequestHistory.put("API_TYPE", API_TYPE);
            apiRequestHistory.put("REQUEST_TEXT", REQUEST_TEXT);
            apiRequestHistory.put("RESPONSE_TEXT", RESPONSE_TEXT);
            apiRequestHistory.put("RESULT", RESULT);
            apiRequestHistory.put("REQUEST_DATE", REQUEST_DATE);
            apiRequestHistory.put("RESPONSE_DATE", RESPONSE_DATE);

            pipeLineService.insertAPILogs(apiRequestHistory);
        }
        catch (Exception ex)
        {
            logger.error(ex.toString());
        }
    }

    @RequestMapping(value="/PipeLineAnalysisForSCM",method = RequestMethod.POST)
    public JSONObject pipeLineAnalysisForSCM(MultipartHttpServletRequest req, @RequestParam HashMap<String , Object> params, @RequestParam("file") MultipartFile[] file) throws IOException {

// 리턴객체 생성
        JSONObject jObj = new JSONObject();

        // 비활성화 유저의 경우 활성화. 그리고 활성화 했는지 아닌지 여부를 boolean에 저장. true = 활성화시킨유저 , false = 활성화 필요없는 유저
        boolean isNeedActivate = pipeLineService.activateUser(params);

        // 파라미터 검증 ( USER_ID 체크 및 활성화여부 체크, 형상번호 )
        boolean isWrongParams = pipeLineService.verifyParamsForSCM(params);

        if(!isWrongParams){
            jObj.put("code","9999");
            jObj.put("message","파라미터 비정상");
            jObj.put("params",params.toString());

            if(isNeedActivate){
                pipeLineService.unActivateUser(params);
            }
//            pipeLineService.savePipeLineLogs(jObj,params);
            return jObj;
        }

        // 분석 요청 유저 LastLoginTime 갱신
        pipeLineService.updateUserLoginTime(params);

        // 파일 검증
        boolean isFileExist = isFileExist(file);

        // 파일 비정상
        if(isFileExist == false){
            jObj.put("code","9999");
            jObj.put("message","파일이 미존재 혹은 분석불가능한 확장자");
            jObj.put("params",params.toString());
            if(isNeedActivate){
                pipeLineService.unActivateUser(params);
            }
//            pipeLineService.savePipeLineLogs(jObj,params);
            return jObj;
        }

        // 분석여부체크
        boolean isAnalysis = pipeLineService.verifyAnalysis(file);

        // 취약점 존재여부 체크 , 기본값 0
        int isWeakness = 0;

        // 분석완료일경우
        if(isAnalysis == true){

            //취약점 없음 1 , 취약점 하나라도 존재 2
            isWeakness = pipeLineService.verifyWeakness(file);

        }

        // 취약점 없을경우
        if(isWeakness == 1){

            jObj.put("code","0000");
            jObj.put("message","취약점 미존재");
            jObj.put("params",params.toString());
            if(isNeedActivate){
                pipeLineService.unActivateUser(params);
            }
//            pipeLineService.savePipeLineLogs(jObj,params);
            return jObj;

        }

        // 취약점 있을경우
        if(isWeakness == 2){

            //실패
            jObj.put("code","9999");
            jObj.put("message","취약점 존재");
            jObj.put("params",params.toString());
            if(isNeedActivate){
                pipeLineService.unActivateUser(params);
            }
//            pipeLineService.savePipeLineLogs(jObj,params);
            return jObj;

        }

        // 분석한적이 없는 파일이 존재하지만, 해당파일이 분석불가능하고, 나머지파일은 모두 취약점이 없을경우
        if(isAnalysis == false){

            int unAnalyizableFileCnt = 0;
            for(MultipartFile mFile : file){
                boolean isFileExt = CommonUtils.isFileExt(mFile.getOriginalFilename());
                if(isFileExt == false) { unAnalyizableFileCnt++; }
            }

            if(unAnalyizableFileCnt > 0){

                logger.info("분석불가능한 파일이 존재합니다.");
                logger.info("분석안한파일이 있을 경우 분석 진행 \n 분석안한 파일이 없을경우 0000 리턴");
                boolean isAnalyizableFileExist = pipeLineService.isAnalyizableFileExist(file);

                //
                if(isAnalyizableFileExist == false){
                    jObj.put("code","0000");
                    jObj.put("message","취약점 미존재");
                    jObj.put("params",params.toString());
                    if(isNeedActivate){
                        pipeLineService.unActivateUser(params);
                    }
//                    pipeLineService.savePipeLineLogs(jObj,params);
                    return jObj;
                }
            }
        }

        // 분석 시작
        try{
//            String PROJECT_ID = "24";                                // 하나은행 공통 PROJECT_ID
            String PROJECT_ID = "1";
            String CSR_NO = ObjectUtils.toString(params.get("CSR_NO")).trim();
            String USER_ID = ObjectUtils.toString(params.get("USER_ID")).trim();
            String SECUREBOARD_IP = PropVO.SECUREBOARD_MANAGEMENT_ADDRESS;
            String SECUREBOARD_PORT = PropVO.SECUREBOARD_MANAGEMENT_PORT;

            // http 통신객체 생성
            HttpClientUtil hcu = new HttpClientUtil();

            // FortifyID 생성 URL
            String POST_URL = "http://"+ SECUREBOARD_IP +":"+ SECUREBOARD_PORT +"/SecureBoard/PipeLine/createPipeFortifyID";
            String TITLE = "["+CSR_NO+"]"+" ( " + CommonUtils.getNowTimeStamp()+" ) "+USER_ID;

            // http 통신 Date Transfer Object 생성
            HashMap<String, Object> httpParams = new HashMap<String, Object>();

            // Transfer Object params put
            httpParams.put("fortifyTitle", TITLE);
            httpParams.put("fortifyType", "0");
            httpParams.put("ID", USER_ID);
            httpParams.put("projectId", PROJECT_ID);

            String FORTIFY_ID = "";
            String FORTIFY_USER_ID = "";

            try{
                // FortifyID 생성
                JSONObject resultJObj = hcu.sendPostForBatch(POST_URL, httpParams);

                FORTIFY_ID = ObjectUtils.toString(resultJObj.get("fortifyID")).trim();
                FORTIFY_USER_ID = ObjectUtils.toString(resultJObj.get("fortifyIDUser")).trim();

            }catch (Exception e){

                logger.error("[" + PROJECT_ID + "] " + e.getMessage());

            }

            // MultipartFile 저장

            String BASEDIR = PropVO.SECUREBOARD_MANAGEMENT_BASEDIR;
            File dir = new File(BASEDIR+"/PIPELINE/"+FORTIFY_ID);
            if(!dir.isDirectory()){
                dir.mkdirs();
            }
            for(MultipartFile mFile : file){

                boolean isAlreadyAnalyzed = pipeLineService.isAlreadyAnalyzed(mFile);
                if(isAlreadyAnalyzed) {
                    continue; // 이미 분석한 파일은 저장하지않음
                }
                String UUID = CommonUtils.getRandomString();
                File UUIDDir = new File(dir+"/"+UUID);
                UUIDDir.mkdirs();

                String fullPath = UUIDDir.getPath()+"/"+mFile.getOriginalFilename();

                byte[] fileData = mFile.getBytes();
                FileOutputStream fos = new FileOutputStream(fullPath);
                fos.write(fileData);

                if(fos != null){
                    fos.close();
                }
            }

            // 파일 검증
            ArrayList<File> fileList = new ArrayList<>();

            CommonUtils.findSubFiles(dir,fileList);

            // 압축파일이 없을 경우

            String sourceFileName = "";

            if( fileList.isEmpty() ){

                jObj.put("code","9999");
                jObj.put("message", "압축파일 미존재");
                jObj.put("params",params.toString());
                if(isNeedActivate){
                    pipeLineService.unActivateUser(params);
                }
//                pipeLineService.savePipeLineLogs(jObj,params);
                return jObj;

            }else{

                //	리스트에서 중복 데이터 제거
                //	분석가능 파일만 다시 리스트에 남기기
                Iterator<File> fileListIter = fileList.iterator();
                while(fileListIter.hasNext()){

                    File f = fileListIter.next();
                    logger.info(ObjectUtils.toString(f).trim());

                }

                // 분석가능한 파일이 존재할경 우
                if(fileList.size() > 0) {


                    // zip파일 생성
                    sourceFileName = dir.getPath() + "/fortify" + CommonUtils.getNowBatchDate() + ".zip";

                    File zipfile = new File(sourceFileName);

                    CompressionUtil cu = new CompressionUtil();
                    boolean isCompress = cu.zip(fileList, zipfile, "UTF-8");

                    // 압축 실패할 경우
                    if(!isCompress){

                        jObj.put("code","9999");
                        jObj.put("message", "압축실패");
                        jObj.put("params",params.toString());
                        if(isNeedActivate){
                            pipeLineService.unActivateUser(params);
                        }
//                        pipeLineService.savePipeLineLogs(jObj,params);
                        return jObj;


                    }

                }
                // 분석가능한 파일이 존재하지 않을 경우
                else{

                    jObj.put("code","9999");
                    jObj.put("message", "분석가능한 파일 미존재");
                    jObj.put("params",params.toString());
                    if(isNeedActivate){
                        pipeLineService.unActivateUser(params);
                    }
//                    pipeLineService.savePipeLineLogs(jObj,params);
                    return jObj;

                }

            }

            // 파일전송 시작

            POST_URL = "http://"+ SECUREBOARD_IP +":"+ SECUREBOARD_PORT +"/SecureBoard/AnalysisRequest/requestPipeLineAnalysisFileUploadForSCM";

            httpParams.clear();

            httpParams.put("finalFortifyID", FORTIFY_ID);
            httpParams.put("finalFortifyType", "0");
            httpParams.put("ID", USER_ID);
            httpParams.put("POSTFILE", sourceFileName);
            httpParams.put("projectId", PROJECT_ID);

            logger.info("[" + PROJECT_ID + "] httpParams : " + httpParams);

            // 쓰레드 분리

            PipeLineWorker worker = new PipeLineWorker();
            worker.setPOST_URL(POST_URL);
            worker.setHttpParams(httpParams);
            worker.start();

            // 파일전송 종료

            jObj.put("code","1111");
            jObj.put("message", "취약점 분석 시작");
            jObj.put("params",params.toString());
            jObj.put("analysisID",FORTIFY_ID);



        }catch (Exception e){
            logger.error(e.getMessage());
        }
        if(isNeedActivate){
            pipeLineService.unActivateUser(params);
        }
//        pipeLineService.savePipeLineLogs(jObj,params);
        // 리턴
        return jObj;

    }

    // fpr분석
    @ResponseBody
    @RequestMapping(value="/pipeLineFprAnalysis",method = RequestMethod.POST)
    public JSONObject pipeLineFprAnalysis(@RequestParam("file") MultipartFile mFile,@RequestParam("userID") String userID){

        // 리턴객체 생성
        JSONObject jObj = new JSONObject();

        // zip파일이 아닐경우 에러 리턴
        if(!mFile.getOriginalFilename().endsWith(".zip") && !mFile.getOriginalFilename().endsWith(".ZIP")){
            jObj.put("msg","zip형식 파일이 아닙니다.");
            return jObj;
        }

        // userID가 없을때는 에러 리턴
        if(userID.isEmpty()){
            jObj.put("msg","userID는 필수입니다.");
            return jObj;
        }

        // DB접근객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

        // 빌드아이디 생성
        String B_BUILDID = CommonUtils.getRandomString();

        // 빌드 제목
        String originalFileName = mFile.getOriginalFilename();

        if (originalFileName != null) {
            int lastIndex = originalFileName.lastIndexOf(".");
            if (lastIndex != -1) {
                originalFileName =  originalFileName.substring(0, lastIndex);
            }
        }
        String B_TITLE = "[Fpr] " + " [" + originalFileName + "]";

        // 빌드 타입
        String B_BUILDTYPE = "0";

        // U_ID ( userID로 들어온 아이디로 분석 )
        String U_ID = ObjectUtils.toString( accountService.getUserInfo(userID).get("UID") );
        if(U_ID.isEmpty()){ // U_ID가 존재하지않을경우, 1번사용자 ( 담당자 ) 아이디로 분석
            U_ID = "1";
        }

        // 프로젝트 ID
        String PROJECT_ID = "";
        dbObjParams.put("CON_MANAGE_TYPE","CM");
        dbObjParams.put("CON_TITLE","PROJECT_ID");
        HashMap<String,Object> projectInfo = configureService.selectConfigure(dbObjParams);
        if(projectInfo != null){
            PROJECT_ID = ObjectUtils.toString(projectInfo.get("VALUE")).trim();
        }

        // 업로드 파일명 선언
        String FileName = "";

        // TB_BUILD INSERT
        dbObjParams.put("B_BUILDID", B_BUILDID);
        dbObjParams.put("B_TITLE", B_TITLE);
        dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
        dbObjParams.put("U_ID", U_ID);
        dbObjParams.put("PROJECT_ID", PROJECT_ID);
        analysisRequestService.insertBuildID(dbObjParams);

        dbObjParams.clear();

        try{
            CompressionUtil cu = new CompressionUtil();

            // zip파일 영문처리
            FileName = cu.convertTxtFileName(CommonUtils.filterFilePath(mFile.getOriginalFilename()));

            // 파일들을 저장할 폴더생성
            File New_WORKDIR = returnWorkPath(MANAGEMENT_WEBBASEDIR,B_BUILDID);
            boolean resultMkdir = New_WORKDIR.mkdirs();

            // 파일저장
            if(resultMkdir){
                File saveFile = new File(New_WORKDIR,FileName);
                try {
                    mFile.transferTo(saveFile);
                } catch (IllegalStateException e) {
                    logger.error(e.getMessage());
                    return null;
                } catch (IOException e) {
                    logger.error(e.getMessage());
                    return null;
                }

                // 파일저장 성공시
                if(saveFile.exists()){

                    File destDir = new File(saveFile.getParent());                                                  // saveFile이 존재하는 폴더
                    int idx = saveFile.getName().lastIndexOf(".");
                    String diffDir = saveFile.getParent().toString() + "/" + saveFile.getName().substring(0, idx);  // saveFile에서 확장자를 제거
                    String[] unzipDestDirs = null;
                    File unzipDestHomeDir = null;
                    unzipDestDirs = cu.unzip(saveFile, destDir, "EUC-KR");                                  // zip파일 압축해제
                    unzipDestHomeDir = new File(ObjectUtils.toString(unzipDestDirs[1]).trim());                     // zip파일 경로

                    // 하위파일들로 파일리스트 생성
                    ArrayList<File> fileList = new ArrayList<File>();
                    cu.findSubFiles(unzipDestHomeDir, fileList);
                    File zipFileName = new File(diffDir + ".zip");

                    // fpr파일 찾고, 파일리스트에서 fpr파일 제거
                    Optional<File> fprFile = fileList.stream()
                            .filter(file -> file.getName().endsWith(".fpr"))
                            .findFirst();
                    fileList.remove(fprFile.get());

                    // B_ID 가져오기
                    dbObjParams.clear();
                    dbObjParams.put("B_BUILDID", B_BUILDID);
                    HashMap<String, Object> resultMap = analysisRequestService.selectBID(dbObjParams);
                    String B_ID = ObjectUtils.toString(resultMap.get("B_ID")).trim();
                    PROJECT_ID = ObjectUtils.toString(resultMap.get("PROJECT_ID")).trim();

                    // TB_FPRLIST 에 저장 후, FL_ID 가져오기
                    dbObjParams.clear();
                    dbObjParams.put("U_ID", U_ID);
                    dbObjParams.put("B_ID", B_ID);
                    dbObjParams.put("B_BUILDID", B_BUILDID);
                    dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
                    dbObjParams.put("FL_FPATH", ObjectUtils.toString(saveFile).trim());

                    dbObjParams.put("FL_ANALYSISTYPE", "0");
                    dbObjParams.put("PROJECT_ID", PROJECT_ID);
                    HashMap<String, Object> result = analysisRequestService.insertFPRListAnalysisRequest(dbObjParams);
                    String FL_ID = ObjectUtils.toString(result.get("FL_ID")).trim();

                    // fpr파일이 존재하지 않을경우 에러 출력
                    File fpr = fprFile.orElseThrow(() -> new RuntimeException("fpr 파일이 존재하지 않습니다."));

                    // fpr파일 생성
                    String fprSavePath = fpr.getParentFile().getParent();
                    String fprSaveFileName = fpr.getName();
                    String fprSaveFullPath = fprSavePath + File.separator + fprSaveFileName;
                    File fprSaveFile = new File(fprSaveFullPath);
                    InputStream inputStream = new FileInputStream(fpr);
                    OutputStream outputStream = new FileOutputStream(fprSaveFile);
                    byte[] buffer = new byte[1024];
                    int bytesRead;

                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                    inputStream.close();
                    outputStream.close();

                    // xml 파일 , pdf 파일 경로 생성
                    String xmlFileName = fprSaveFile.getAbsolutePath().substring(0,fprSaveFile.getAbsolutePath().length()-4) + ".xml";
                    String pdfFileName = fprSaveFile.getAbsolutePath().substring(0,fprSaveFile.getAbsolutePath().length()-4) + ".pdf";

                    // fpr을 이용해서 pdf,xml 파일 생성
                    createFortifyFile(fprSaveFile.getAbsolutePath(),xmlFileName,pdfFileName);

                    // xml,pdf 파일 객체 생성
                    File xmlFile = new File(xmlFileName);
                    File pdfFile = new File(pdfFileName);

                    // 분석결과 변환
                    dbObjParams.clear();
                    dbObjParams.put("FL_ID",FL_ID);
                    analysisRequestService.updateFPRListTransAnalysisResults(dbObjParams);

                    SecureBoardSAXParser xmlParser = new SecureBoardSAXParser(ObjectUtils.toString(xmlFile).trim());
                    xmlParser.parse();

                    //	--	TB_CATEGORY INSERT, UPDATE
                    HashMap<String, HashMap<String, Object>> categoryInfoList = xmlParser.getCategoryInfoList();
                    HashMap<String, HashMap<String, Object>> dbCategoryMap = new HashMap<String, HashMap<String, Object>>();
                    ArrayList<HashMap<String, Object>> cateList = analysisRequestService.selectCategoryList();
                    for (HashMap<String, Object> dbCategory : cateList) {
                        dbCategoryMap.put(ObjectUtils.toString(dbCategory.get("CATEGORY_HASH")).trim(), dbCategory);
                    }

                    for (String categoryKey : categoryInfoList.keySet()) {
                        if (dbCategoryMap.containsKey(categoryKey)) {
                            HashMap<String, Object> tmp = categoryInfoList.get(categoryKey);
                            HashMap<String, Object> dbCategory = dbCategoryMap.get(categoryKey);

                            if (!dbCategory.get("RECOMMEND_HASH").equals(tmp.get("RECOMMEND_HASH")) ||
                                    !dbCategory.get("EXPLANATION_HASH").equals(tmp.get("EXPLANATION_HASH")) ||
                                    !dbCategory.get("TIPS_HASH").equals(tmp.get("TIPS_HASH"))) {

                                analysisRequestService.updateCategory(tmp);
                                categoryInfoList.get(categoryKey).put("CATE_ID", dbCategory.get("CATE_ID"));
                            } else {
                                categoryInfoList.get(categoryKey).put("CATE_ID", dbCategory.get("CATE_ID"));
                            }
                        } else {
                            analysisRequestService.insertCategory(categoryInfoList.get(categoryKey));
                        }
                    }

                    //	--	TB_FPRDETAIL INSERT
                    int Critical = 0;
                    int High = 0;
                    int Medium = 0;
                    int Low = 0;
                    ArrayList<HashMap<String, Object>> fprDetailList = xmlParser.getFprDetailList();
                    for (HashMap<String, Object> fprDetailMap : fprDetailList) {

                        // 예외 파일 처리
                        String FD_NAME = ObjectUtils.toString(fprDetailMap.get("FD_FNAME")).trim().toLowerCase();

                        if( isSuppressFile(FD_NAME))
                        {
                            continue;
                        }


                        fprDetailMap.put("CATE_ID", categoryInfoList.get(fprDetailMap.get("CATEGORYHASH")).get("CATE_ID"));

                        String FD_LEVEL = ObjectUtils.toString(fprDetailMap.get("FD_LEVEL")).trim();
                        if (FD_LEVEL.equals("4")) {
                            Critical += 1;
                        } else if (FD_LEVEL.equals("3")) {
                            High += 1;
                        } else if (FD_LEVEL.equals("2")) {
                            Medium += 1;
                        } else if (FD_LEVEL.equals("1")) {
                            Low += 1;
                        }

                        dbObjParams.clear();
                        dbObjParams.put("FD_FPATH", fprDetailMap.get("FD_FPATH"));
                        dbObjParams.put("FD_FNAME", fprDetailMap.get("FD_FNAME"));
                        dbObjParams.put("FD_LINENO", fprDetailMap.get("FD_LINENO"));
                        dbObjParams.put("FD_CODE", fprDetailMap.get("FD_CODE"));
                        dbObjParams.put("FD_ABSTRACT", fprDetailMap.get("FD_ABSTRACT"));
                        dbObjParams.put("FD_ANALYSISIID", fprDetailMap.get("FD_ANALYSISIID"));
                        dbObjParams.put("FD_LEVEL", FD_LEVEL);
                        dbObjParams.put("FL_ID", FL_ID);
                        dbObjParams.put("CATE_ID", fprDetailMap.get("CATE_ID"));
                        dbObjParams.put("B_ID", B_ID);
                        dbObjParams.put("U_ID", U_ID);
                        dbObjParams.put("PROJECT_ID", PROJECT_ID);
                        analysisRequestService.insertAnalysisResultToTBFPRDETAIL(dbObjParams);
                    }
                    analysisRequestService.updateFprDetail();




                    //	--	TB_FILEHASH INSERT
                    Iterator<File> fileListIter = fileList.iterator();
                    while (fileListIter.hasNext()) {
                        File f = fileListIter.next();
                        if (!CommonUtils.isFileExt(ObjectUtils.toString(f).trim())) {
                            fileListIter.remove();
                        } else if (f.isDirectory()) {
                            fileListIter.remove();
                        }
                    }

                    File subStrDir = new File(destDir, FilenameUtils.getBaseName(mFile.getName()));

                    // file \r remove
                    FileReader fr = null;
                    BufferedReader br = null;
                    BufferedWriter bw = null;

                    java.util.Date date = new java.util.Date();
                    SimpleDateFormat smf = new SimpleDateFormat("yyyyMMddHHmmss");
                    String nowDate = smf.format(date);

                    File dir = new File(CommonUtils.filterFilePath(MANAGEMENT_UNIXHASHDIR), nowDate);

                    if (!dir.exists()) {
                        dir.mkdirs();
                    }

                    for (File f : fileList) {
                        if (f != null) {
                            File chFile = new File(dir, f.getName());
                            dbObjParams.clear();
                            try {
                                fr = new FileReader(f);
                                br = new BufferedReader(fr);
                                bw = new BufferedWriter(new FileWriter(chFile));
                                String read = null;
                                while ((read = br.readLine()) != null) {
                                    //read = read.replaceAll("//r", "");
                                    bw.write(read);
                                    bw.write("\n");
                                }
                                bw.flush();


                                // 예외 파일 처리
                                String FD_NAME = ObjectUtils.toString(f.getName()).trim().toLowerCase();

                                if( isSuppressFile(FD_NAME))
                                {
                                    continue;
                                }

                                // 상대경로처리
                                String[] strArr = f.getPath().substring(subStrDir.getPath().length() + 1, f.getPath().length()).split("/");
                                int strArrLen = strArr.length;
                                String REL_FPATH = "";
                                if(strArrLen >=2 ){
                                    REL_FPATH = "/" + strArr[strArrLen-2] + "/" + strArr[strArrLen-1];
                                }else{
                                    REL_FPATH = f.getPath().substring(subStrDir.getPath().length() + 1, f.getPath().length());
                                }


                                dbObjParams.put("FH_FPATH", REL_FPATH);
                                dbObjParams.put("FH_FNAME", ObjectUtils.toString(f.getName()).trim());
                                dbObjParams.put("FH_FHASH", CommonUtils.getFileHashSHA256(ObjectUtils.toString(f).trim()));
                                dbObjParams.put("B_ID", B_ID);
                                dbObjParams.put("U_ID", U_ID);
                                dbObjParams.put("FL_ID", FL_ID);
                                analysisRequestService.insertFileHash(dbObjParams);

                                dbObjParams.clear();

                            } catch (FileNotFoundException e) {
                                logger.error("FileNotFoundException : " + e);
                            } catch (IOException e) {
                                logger.error("BufferedWriter Write IOException : " + e);
                            } finally {
                                try {
                                    if (bw != null) {
                                        bw.close();
                                    }
                                    if (br != null) {
                                        br.close();
                                    }
                                    if (fr != null) {
                                        fr.close();
                                    }
                                } catch (IOException e) {
                                    logger.error("BufferedReader&&FileReader Close IOException : " + e);
                                }
                            }

                        }
                    }

                    /** 여기서 부터 FD_FHASH 기록을 위한 비교 로직 start**/
                    HashMap<String,String> fileHashMap = new HashMap<>();
                    ArrayList<HashMap<String,Object>> fileHashList = analysisRequestService.selectFileHashListByFlId(FL_ID);
                    for(HashMap<String,Object> fileHashTableData : fileHashList){
                        String fhFPath = ObjectUtils.toString(fileHashTableData.get("FH_FPATH")).trim();
                        String fhFHash = ObjectUtils.toString(fileHashTableData.get("FH_FHASH")).trim();
                        if(fhFPath.contains("\\")){
                            fhFPath = fhFPath.replace("\\","/");
                        }
                        fileHashMap.put(fhFPath,fhFHash);
                    }

                    ArrayList<HashMap<String, Object>> fprDetailListByFlId = analysisRequestService.selectFprDetailListByFlId(FL_ID);

                    for(HashMap<String,Object> fprDetailMap : fprDetailListByFlId){
                        String fdFName = ObjectUtils.toString(fprDetailMap.get("FD_FNAME")).trim();
                        String fdFPath = ObjectUtils.toString(fprDetailMap.get("FD_FPATH")).trim();
                        String bestMatchingPath = null;
                        int maxLCSLength = 0;

                        for (String fhFPath : fileHashMap.keySet()) {
                            int lcsLength = CommonUtils.findLCS(fhFPath, fdFPath);
                            if (lcsLength > maxLCSLength || (lcsLength == maxLCSLength && fhFPath.length() < (bestMatchingPath == null ? Integer.MAX_VALUE : bestMatchingPath.length()))) {
                                maxLCSLength = lcsLength;
                                bestMatchingPath = fhFPath;
                            }
                        }

                        if (bestMatchingPath != null) {
                            String fhFHash = fileHashMap.get(bestMatchingPath);

                            dbObjParams.clear();
                            dbObjParams.put("FD_FHASH", fhFHash);
                            dbObjParams.put("FD_FNAME", fdFName);
                            dbObjParams.put("FD_FPATH", fdFPath);
                            dbObjParams.put("FL_ID", FL_ID);

                            analysisRequestService.updateFprdetailFilehash(dbObjParams);
                        }
                    }
                    /** 여기서 부터 FD_FHASH 기록을 위한 비교 로직 end **/


                    //	XLSX 파일 생성
                    //	destDir
                    File xlsxFile = null;

                    //	--	TB_FPRLIST UPDATE (FL_ID)
                    dbObjParams.clear();
                    //dbObjParams.put("FL_FPRNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(fprFile.get()).trim()));
                    String dbFprName = ObjectUtils.toString(xmlFile).trim().replace(".xml",".fpr");
                    dbObjParams.put("FL_FPRNAME", CommonUtils.getEncodeBase64(dbFprName));
                    dbObjParams.put("FL_XMLNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(xmlFile).trim()));
                    dbObjParams.put("FL_PDFNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(pdfFile).trim()));
                    dbObjParams.put("FL_XLSXNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(xlsxFile).trim()));
                    dbObjParams.put("FL_NFILE", xmlParser.getFileCount());
                    dbObjParams.put("FL_LOC", xmlParser.getLinesOfCode());
                    dbObjParams.put("FL_CRITICALCNT", Critical);
                    dbObjParams.put("FL_HIGHCNT", High);
                    dbObjParams.put("FL_MEDIUMCNT", Medium);
                    dbObjParams.put("FL_LOWCNT", Low);
                    dbObjParams.put("FL_ID", FL_ID);

                    if (dbObjParams.get("FL_NFILE").equals(""))
                        dbObjParams.put("FL_NFILE", 0);
                    if (dbObjParams.get("FL_LOC").equals(""))
                        dbObjParams.put("FL_LOC", 0);

                    analysisRequestService.updateFPRListAnalysisResults(dbObjParams);

                    //	TB_build filelist 업데이트

                    int fileCount = 1;
                    for (int i = 0; i < fileList.size(); i++) {

                        // 예외 파일 처리
                        String FD_NAME = ObjectUtils.toString(fileList.get(i).getName()).trim().toLowerCase();

                        if( isSuppressFile(FD_NAME))
                        {
                            continue;
                        }


                        jObj.put("file" + fileCount, ObjectUtils.toString(fileList.get(i).getName()));

                        fileCount++;
                    }

                    //	filter 데이터 파라미터 만들기
                    JSONObject B_IIDLIST = new JSONObject();
                    ArrayList<String> showPolicyCategoryList = analysisRequestService.showPolicyCategoryList(PROJECT_ID);
                    ArrayList<String> showPolicyDefaultList = analysisRequestService.showPolicyDefaultList();
                    ArrayList<String> selectFprDetailSuppressList = analysisRequestService.selectFprDetailSuppressList(B_ID);
                    ArrayList<String> selectJunsuFprDetailSuppressList = analysisRequestService.selectJunsuFprDetailSuppressList(B_ID);

                    selectFprDetailSuppressList.addAll(selectJunsuFprDetailSuppressList);

                    ArrayList<String> filterList = new ArrayList<String>(new HashSet<String>(ListUtils.union(ListUtils.union(showPolicyCategoryList, selectFprDetailSuppressList), showPolicyDefaultList)));


                    if (filterList.size() > 0) {
                        Collections.sort(filterList);
                        for (int i = 0; i < filterList.size(); i++) {
                            B_IIDLIST.put(i, ObjectUtils.toString(filterList.get(i)).trim());
                        }
                    } else {
                    }


                    dbObjParams.clear();
                    dbObjParams.put("B_FILELIST", jObj.toJSONString());
                    dbObjParams.put("B_FILELISTCNT", fileCount - 1);
                    if (B_IIDLIST.size() > 0) {
                        dbObjParams.put("B_IIDLIST", B_IIDLIST.toJSONString());
                    } else {
                        dbObjParams.put("B_IIDLIST", "");
                    }
                    dbObjParams.put("B_ID", B_ID);
                    if (Critical == 0 && High == 0 && Medium == 0 && Low == 0) {
                        //	Critical, High, Medium, Low = 0 일 경우 해당 B_BID 는 더 이상 사용 불가능
                        dbObjParams.put("B_USEYN", "N");
                    } else {
                        dbObjParams.put("B_USEYN", "Y");
                    }
                    analysisRequestService.updateBuild(dbObjParams);

                    //	분석 완료
                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    analysisRequestService.updateFPRListCompleteAnalysis(dbObjParams);

                    logger.info("AnalysisSCA END !!");

                    logger.info("일반 예외처리 연동 시작 !!");
                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    analysisRequestService.updateFPRListCompleteAnalysis(dbObjParams);
                    analysisRequestService.updateSuppressed(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_LEVEL", "4");
                    dbObjParams.put("FD_SUPPRESS", "0");
                    int CriticalCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_LEVEL", "3");
                    dbObjParams.put("FD_SUPPRESS", "0");
                    int HighCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_LEVEL", "2");
                    dbObjParams.put("FD_SUPPRESS", "0");
                    int MediumCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_LEVEL", "1");
                    dbObjParams.put("FD_SUPPRESS", "0");
                    int LowCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FL_CRITICALCNT", Integer.valueOf(CriticalCnt));
                    dbObjParams.put("FL_HIGHCNT", Integer.valueOf(HighCnt));
                    dbObjParams.put("FL_MEDIUMCNT", Integer.valueOf(MediumCnt));
                    dbObjParams.put("FL_LOWCNT", Integer.valueOf(LowCnt));
                    analysisResultsDetailService.updateLevelCnt(dbObjParams);
                    if ((CriticalCnt == 0) && (HighCnt == 0) && (MediumCnt == 0) && (LowCnt == 0)) {
                        dbObjParams.clear();
                        dbObjParams.put("B_USEYN", "N");
                        dbObjParams.put("FL_ID", FL_ID);
                        analysisResultsDetailService.updateBuildUseYN(dbObjParams);
                    } else {
                        dbObjParams.clear();
                        dbObjParams.put("B_USEYN", "Y");
                        dbObjParams.put("FL_ID", FL_ID);
                        analysisResultsDetailService.updateBuildUseYN(dbObjParams);
                    }


                    // 모든 작업 종료 후 파일 압축
                    cu.zip(fileList, saveFile, "UTF-8");

                }// End 파일저장성공


            }
        }catch(Exception ex){
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);

            pw.append("+++Start printing trace:\n");
            ex.printStackTrace(pw);
            pw.append("---Finish printing trace");
            logger.error(sw.toString());
        }



        jObj.put("msg","분석 등록 종료");
        return jObj;
    }

    public File returnWorkPath(String rootDir, String BuildID){
        Date nowDateTime = new Date();

        SimpleDateFormat dateSdf = new SimpleDateFormat("yyyy_MM_dd");
        String nowDate = dateSdf.format(nowDateTime);

        SimpleDateFormat timeSdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String nowTime = timeSdf.format(nowDateTime);

        File M_BASEDIR = new File(CommonUtils.filterFilePath(rootDir), BuildID);
        File Temp_WORKDIR = new File(M_BASEDIR, nowDate);
        File New_WORKDIR = new File(Temp_WORKDIR, nowTime);

        return New_WORKDIR;
    }

    private boolean isSuppressFile(String fileName)
    {

        boolean isPermissionFileExt = false;

        try
        {
            if( !StringUtils.hasText(fileName) ) {
                return false;
            }

            String[] fileNameArr = fileName.split("\\.");

            if( fileNameArr.length == 0 ) {
                return false;
            }

            String ext = fileNameArr[fileNameArr.length - 1].toUpperCase();


            for( int i = 0; i < PERMISSION_FILE_EXT_ARR.length; i++ ) {
                if( PERMISSION_FILE_EXT_ARR[i].equals(ext) ) {
                    isPermissionFileExt = true;
                    break;
                }
            }
        }
        catch (Exception ex)
        {
            logger.error(ex.toString());
        }

        return isPermissionFileExt;
    }

    private void createFortifyFile(String fprFileName,String xmlFileName,String pdfFileName) {
        ArrayList<String> ConvertFprToXml_SCA = ConvertFprToXml_SCA(fprFileName,xmlFileName);
        ArrayList<String> ConvertFprToPdf_SCA = ConvertFprToPdf_SCA(fprFileName,pdfFileName);
        CommonUtils.runProcessBuilder(ConvertFprToXml_SCA);
        CommonUtils.runProcessBuilder(ConvertFprToPdf_SCA);
    }

    public ArrayList<String> ConvertFprToXml_SCA(String fprFilePath, String xmlFilePath ){
        ArrayList<String> cmd = new ArrayList<String>();
        cmd.add(FORTIFY_REPORT_COMMAND);
        cmd.add("-format");
        cmd.add("xml");
        cmd.add("-Xmx5G");
        cmd.add("-f");
        cmd.add(xmlFilePath);
        cmd.add("-source");
        cmd.add(fprFilePath);
        cmd.add("-template");
        cmd.add(FORTIFY_REPORT_SIMPLE_TEMPLATE); //simple template

        return cmd;
    }

    public ArrayList<String> ConvertFprToPdf_SCA(String fprFilePath, String pdfFilePath ){
        ArrayList<String> cmd = new ArrayList<String>();
        cmd.add(FORTIFY_REPORT_COMMAND);
        cmd.add("-format");
        cmd.add("pdf");
        cmd.add("-Xmx5G");
        cmd.add("-f");
        cmd.add(pdfFilePath);
        cmd.add("-source");
        cmd.add(fprFilePath);
        cmd.add("-template");
        cmd.add(FORTIFY_REPORT_TEMPLATE);


        return cmd;
    }

    @ResponseBody
    @RequestMapping(value="/pipeLineMbsAnalysis",method = RequestMethod.POST)
    public JSONObject pipeLineMbsAnalysis(@RequestParam("file") MultipartFile mFile,@RequestParam("userID") String userID, @RequestParam("B_BUILDID") String B_BUILDID){

        logger.info("mbs Analysis Start!!");
        // 리턴객체 생성
        JSONObject jObj = new JSONObject();

        // zip파일이 아닐경우 에러 리턴
        if(!mFile.getOriginalFilename().endsWith(".zip") && !mFile.getOriginalFilename().endsWith(".ZIP")){
            jObj.put("msg","zip파일 형식이 아닙니다.");
            return jObj;
        }

        // userID가 없을때는 에러 리턴
        if(userID.isEmpty()){
            jObj.put("msg","userID는 필수입니다.");
            return jObj;
        }

        // DB접근객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

        // 빌드아이디 생성
        //String B_BUILDID = CommonUtils.getRandomString();

        // 빌드 제목
        String originalFileName = mFile.getOriginalFilename();

        if(originalFileName != null){
            int lastIndex = originalFileName.lastIndexOf(".");
            if(lastIndex != -1){
                originalFileName = originalFileName.substring(0,lastIndex);
            }
        }

        String B_TITLE = "[Mbs] " + " [" + originalFileName + "]";

        // 빌드 타입
        String B_BUILDTYPE = "0";

        // U_ID (userID 변수로 들어온 아이디로 분석)
        String U_ID = ObjectUtils.toString( accountService.getUserInfo(userID).get("UID") );
        if(U_ID.isEmpty()){ // U_ID가 존재하지않을경우, 1번사용자 ( 담당자 ) 아이디로 분석
            U_ID = "1";
        }

        // 프로젝트 ID
        String PROJECT_ID = "";
        dbObjParams.put("CON_MANAGE_TYPE","CM");
        dbObjParams.put("CON_TITLE","PROJECT_ID");
        HashMap<String,Object> projectInfo = configureService.selectConfigure(dbObjParams);
        if(projectInfo != null){
            PROJECT_ID = ObjectUtils.toString(projectInfo.get("VALUE")).trim();
        }

        // 업로드 파일명 선언
        String FileName = "";

        // TB_BUILD INSERT
        dbObjParams.put("B_BUILDID", B_BUILDID);
        dbObjParams.put("B_TITLE", B_TITLE);
        dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
        dbObjParams.put("U_ID", U_ID);
        dbObjParams.put("PROJECT_ID", PROJECT_ID);
        analysisRequestService.insertBuildID(dbObjParams);

        dbObjParams.clear();

        try{
            CompressionUtil cu = new CompressionUtil();

            // zip파일 영문처리
            FileName = cu.convertTxtFileName(CommonUtils.filterFilePath(mFile.getOriginalFilename()));

            // 파일들을 저장할 폴더생성
            File New_WORKDIR = returnWorkPath(MANAGEMENT_WEBBASEDIR,B_BUILDID);
            boolean resultMkdir = New_WORKDIR.mkdirs();

            // 파일 저장
            if(resultMkdir){
                File saveFile = new File(New_WORKDIR,FileName);
                try {
                    mFile.transferTo(saveFile);
                } catch (IllegalStateException e) {
                    logger.error(e.getMessage());
                    return null;
                } catch (IOException e) {
                    logger.error(e.getMessage());
                    return null;
                }

                // 파일저장 성공시
                if(saveFile.exists()){

                    File destDir = new File(saveFile.getParent());                                                  // saveFile이 존재하는 폴더
                    int idx = saveFile.getName().lastIndexOf(".");
                    String diffDir = saveFile.getParent().toString() + "/" + saveFile.getName().substring(0, idx);  // saveFile에서 확장자를 제거
                    String[] unzipDestDirs = null;
                    File unzipDestHomeDir = null;
                    unzipDestDirs = cu.unzip(saveFile, destDir, "EUC-KR");                                  // zip파일 압축해제
                    unzipDestHomeDir = new File(ObjectUtils.toString(unzipDestDirs[1]).trim());                     // zip파일 경로
                    File destHomeDir = new File(ObjectUtils.toString(unzipDestDirs[0]).trim());                     // 압축파일 디렉토리
                    // 하위파일들로 파일리스트 생성
                    ArrayList<File> fileList = new ArrayList<File>();
                    cu.findSubFiles(unzipDestHomeDir, fileList);
                    File zipFileName = new File(diffDir + ".zip");

                    // mbs파일 찾고, 파일리스트에서 fpr파일 제거
                    Optional<File> mbsFile = fileList.stream()
                            .filter(file -> file.getName().endsWith(".mbs"))
                            .findFirst();
                    fileList.remove(mbsFile.get());

                    // B_ID 가져오기
                    dbObjParams.clear();
                    dbObjParams.put("B_BUILDID", B_BUILDID);
                    HashMap<String, Object> resultMap = analysisRequestService.selectBID(dbObjParams);
                    String B_ID = ObjectUtils.toString(resultMap.get("B_ID")).trim();
                    PROJECT_ID = ObjectUtils.toString(resultMap.get("PROJECT_ID")).trim();

                    // TB_FPRLIST 에 저장 후, FL_ID 가져오기
                    dbObjParams.clear();
                    dbObjParams.put("U_ID", U_ID);
                    dbObjParams.put("B_ID", B_ID);
                    dbObjParams.put("B_BUILDID", B_BUILDID);
                    dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
                    dbObjParams.put("FL_FPATH", ObjectUtils.toString(saveFile).trim());

                    dbObjParams.put("FL_ANALYSISTYPE", "0");
                    dbObjParams.put("PROJECT_ID", PROJECT_ID);
                    HashMap<String, Object> result = analysisRequestService.insertFPRListAnalysisRequest(dbObjParams);
                    String FL_ID = ObjectUtils.toString(result.get("FL_ID")).trim();

                    // mbs파일이 존재하지 않을경우 에러 출력
                    File mbs = mbsFile.orElseThrow(() -> new RuntimeException("fpr 파일이 존재하지 않습니다."));

                    // mbs파일 생성 (mbsSaveFile = mbs파일)
                    String mbsSavePath = mbs.getParentFile().getParent();
                    String mbsSaveFileName = mbs.getName();
                    String mbsSaveFullPath = mbsSavePath + File.separator + mbsSaveFileName;
                    File mbsSaveFile = new File(mbsSaveFullPath);
                    InputStream inputStream = new FileInputStream(mbs);
                    OutputStream outputStream = new FileOutputStream(mbsSaveFile);
                    byte[] buffer = new byte[1024];
                    int bytesRead;

                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                    inputStream.close();
                    outputStream.close();

                    // 분석서버랑 통신
                    HashMap<String, Object> analysisParams = new HashMap<String, Object>();

                    // 분석서버에 전송할 데이터 객체
                    JSONObject httpJObjParams = new JSONObject();

                    // 필터파일 생성
                    ArrayList<String> showPolicyCategoryList = analysisRequestService.showPolicyCategoryList(PROJECT_ID);
                    ArrayList<String> showPolicyDefaultList = analysisRequestService.showPolicyDefaultList();
                    ArrayList<String> selectFprDetailSuppressList = analysisRequestService.selectFprDetailSuppressList(B_ID);
                    ArrayList<String> selectJunsuFprDetailSuppressList = analysisRequestService.selectJunsuFprDetailSuppressList(B_ID);

                    selectFprDetailSuppressList.addAll(selectJunsuFprDetailSuppressList);
                    ArrayList<String> filterList = new ArrayList<String>(new HashSet<String>(ListUtils.union(ListUtils.union(showPolicyCategoryList, selectFprDetailSuppressList), showPolicyDefaultList)));

                    // B_IIDLIST
                    JSONObject B_IIDLIST = new JSONObject();

                    if (filterList.size() > 0) {
                        Collections.sort(filterList);
                        for (int i = 0; i < filterList.size(); i++) {
                            B_IIDLIST.put(i, ObjectUtils.toString(filterList.get(i)).trim());
                        }
                        httpJObjParams.put("filter", B_IIDLIST.toJSONString());
                    } else {
                        httpJObjParams.put("filter", "");
                    }

                    // 프로젝트 분석 설정 조회
                    HashMap<String, Object> projectAnalysisConfigure = analysisRequestService.selectAnalysisConfigureByProjectId(Integer.parseInt(PROJECT_ID));
                    String javaVersion = ObjectUtils.toString(projectAnalysisConfigure.get("JAVA_VERSION"));
                    String encoding = ObjectUtils.toString(projectAnalysisConfigure.get("ENCODING"));
                    String analysisMemory = ObjectUtils.toString(projectAnalysisConfigure.get("ANALYSIS_MEMORY"));

                    httpJObjParams.put("B_BUILDID", B_BUILDID);

                    //	빌드 타입(0:일반, 1:전수, 2:긴급)
                    httpJObjParams.put("B_BUILDTYPE", B_BUILDTYPE);

                    // 분석 정보 전달

                    // C , Java 파일 구분
                    // Java : 10 , C : 20, c# : 30, ERROR : 99
                    String BUILD_TYPE = CommonUtils.getIsJava(fileList);
                    logger.info("=========== BUILD_TYPE : " + BUILD_TYPE);
                    if (BUILD_TYPE.equals("99")) {
                        // C, JAVA 파일이 혼합된 경우
                        dbObjParams.clear();
                        dbObjParams.put("FL_ID", FL_ID);
                        analysisRequestService.updateFPRListFailedAnalysisRequestNoSourceFile(dbObjParams);
                        jObj.put("msg","BUILD_TYPE ERROR");
                        return jObj;
                    }

                    httpJObjParams.put("BUILD_TYPE", BUILD_TYPE);
                    httpJObjParams.put("FL_ID", FL_ID);
                    httpJObjParams.put("javaVersion", javaVersion);
                    httpJObjParams.put("encoding", encoding);
                    httpJObjParams.put("analysisMemory", analysisMemory);
                    httpJObjParams.put("time", CommonUtils.getNowTimeStamp());

                    String POSTDATA = null;
                    try {
                        ARIACipher cipher = new ARIACipher("analysisData");
                        POSTDATA = cipher.encryptString(httpJObjParams.toJSONString());
                    } catch (InvalidKeyException e) {
                        logger.error(e.getMessage());
                        jObj.put("msg","httpParams encryptError");
                        return jObj;
                    }

                    // 분석서버와 통신하기 위한 params 설정
                    analysisParams.clear();
                    analysisParams.put("POSTDATA", POSTDATA);
                    analysisParams.put("POSTFILE", mbsFile.get());

                    dbObjParams.clear();
                    dbObjParams.put("SCON_TYPE", "ANALYSIS");
                    HashMap<String, Object> analysisServerInfo = analysisRequestService.selectServerInfo(dbObjParams);
                    String analysisServerIP = CommonUtils.getDecodeBase64(ObjectUtils.toString(analysisServerInfo.get("SCON_IP")).trim());
                    String analysisServerPort = CommonUtils.getDecodeBase64(ObjectUtils.toString(analysisServerInfo.get("SCON_PORT")).trim());
                    String AnalysisServerURL = "http://" + analysisServerIP + ":" + analysisServerPort + "/SecureBoardAnalysisServer/Analysis";

                    // 분석서버와 통신하기위한 객체 생성
                    HttpClientUtil hcu = new HttpClientUtil();

                    logger.info("분석 서버 전송 시작");

                    JSONObject analysisServerJObj = hcu.sendMultipartPost(AnalysisServerURL, analysisParams);
                    if (analysisServerJObj == null) {
                        logger.error("Analysis Error !!");
                        jObj.put("msg","Analysis Error !!");
                        return jObj;
                    }
                    logger.info("분석 서버 전송 완료");

                    String fprFileName = null;
                    String xmlFileName = null;
                    String pdfFileName = null;
                    String filterFileName = null;
                    try {
                        ARIACipher cipher = new ARIACipher("analysisData");
                        fprFileName = cipher.decryptString(ObjectUtils.toString(analysisServerJObj.get("fprFilePath")).trim());
                        xmlFileName = cipher.decryptString(ObjectUtils.toString(analysisServerJObj.get("xmlFilePath")).trim());
                        pdfFileName = cipher.decryptString(ObjectUtils.toString(analysisServerJObj.get("pdfFilePath")).trim());
                        filterFileName = cipher.decryptString(ObjectUtils.toString(analysisServerJObj.get("filterFilePath")).trim());
                    } catch (InvalidKeyException e) {
                        logger.error("ARIACipher Error !!");
                        jObj.put("msg","ARIACipher Error !!");
                        return jObj;
                    }

                    AnalysisServerURL = "http://" + analysisServerIP + ":" + analysisServerPort + "/SecureBoardAnalysisServer/FprDownload";
                    File sourceFprFile = new File(fprFileName);
                    File fprFile = hcu.sendGetFile(AnalysisServerURL, sourceFprFile, destHomeDir);
                    if (!fprFile.exists()) {
                        logger.error("DownLoad FPR File Failed!!");
                        jObj.put("msg","DownLoad FPR File Failed!!");
                        return jObj;
                    }

                    AnalysisServerURL = "http://" + analysisServerIP + ":" + analysisServerPort + "/SecureBoardAnalysisServer/XmlDownload";
                    File sourceXmlFile = new File(xmlFileName);
                    File xmlFile = hcu.sendGetFile(AnalysisServerURL, sourceXmlFile, destHomeDir);
                    if (!xmlFile.exists()) {
                        logger.error("DownLoad XML File Failed!!");
                        jObj.put("msg","DownLoad XML File Failed!!");
                        return jObj;
                    }

                    AnalysisServerURL = "http://" + analysisServerIP + ":" + analysisServerPort + "/SecureBoardAnalysisServer/PdfDownload";
                    File sourcePdfFile = new File(pdfFileName);
                    File pdfFile = hcu.sendGetFile(AnalysisServerURL, sourcePdfFile, destHomeDir);
                    if (!pdfFile.exists()) {
                        logger.error("DownLoad PDF File Failed!!");
                        jObj.put("msg","DownLoad PDF File Failed!!");
                        return jObj;
                    }

                    AnalysisServerURL = "http://" + analysisServerIP + ":" + analysisServerPort + "/SecureBoardAnalysisServer/FilterDownload";
                    File sourceFilterFile = new File(filterFileName);
                    File filterFile = hcu.sendGetFile(AnalysisServerURL, sourceFilterFile, destHomeDir);
                    if (filterList.size() > 0) {
                        if (!filterFile.exists()) {
                            logger.error("DownLoad Filter File Failed!!");
                            jObj.put("msg","DownLoad Filter File Failed!!");
                            return jObj;
                        }
                    }

                    //	분석결과변환
                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    analysisRequestService.updateFPRListTransAnalysisResults(dbObjParams);

                    SecureBoardSAXParser xmlParser = new SecureBoardSAXParser(ObjectUtils.toString(xmlFile).trim());
                    xmlParser.parse();

                    //	--	TB_CATEGORY INSERT, UPDATE
                    HashMap<String, HashMap<String, Object>> categoryInfoList = xmlParser.getCategoryInfoList();
                    HashMap<String, HashMap<String, Object>> dbCategoryMap = new HashMap<String, HashMap<String, Object>>();
                    ArrayList<HashMap<String, Object>> cateList = analysisRequestService.selectCategoryList();
                    for (HashMap<String, Object> dbCategory : cateList) {
                        dbCategoryMap.put(ObjectUtils.toString(dbCategory.get("CATEGORY_HASH")).trim(), dbCategory);
                    }

                    for (String categoryKey : categoryInfoList.keySet()) {
                        if (dbCategoryMap.containsKey(categoryKey)) {
                            HashMap<String, Object> tmp = categoryInfoList.get(categoryKey);
                            HashMap<String, Object> dbCategory = dbCategoryMap.get(categoryKey);

                            if (!dbCategory.get("RECOMMEND_HASH").equals(tmp.get("RECOMMEND_HASH")) ||
                                    !dbCategory.get("EXPLANATION_HASH").equals(tmp.get("EXPLANATION_HASH")) ||
                                    !dbCategory.get("TIPS_HASH").equals(tmp.get("TIPS_HASH"))) {

                                analysisRequestService.updateCategory(tmp);
                                categoryInfoList.get(categoryKey).put("CATE_ID", dbCategory.get("CATE_ID"));
                            } else {
                                categoryInfoList.get(categoryKey).put("CATE_ID", dbCategory.get("CATE_ID"));
                            }
                        } else {
                            analysisRequestService.insertCategory(categoryInfoList.get(categoryKey));
                        }
                    }

                    //	--	TB_FPRDETAIL INSERT
                    //	Critical : 4, High : 3, Medium : 2, Low : 1
                    int Critical = 0;
                    int High = 0;
                    int Medium = 0;
                    int Low = 0;
                    ArrayList<HashMap<String, Object>> fprDetailList = xmlParser.getFprDetailList();
                    for (HashMap<String, Object> fprDetailMap : fprDetailList) {

                        // 예외 파일 처리
                        String FD_NAME = ObjectUtils.toString(fprDetailMap.get("FD_FNAME")).trim().toLowerCase();

                        if( isSuppressFile(FD_NAME))
                        {
                            continue;
                        }


                        fprDetailMap.put("CATE_ID", categoryInfoList.get(fprDetailMap.get("CATEGORYHASH")).get("CATE_ID"));

                        String FD_LEVEL = ObjectUtils.toString(fprDetailMap.get("FD_LEVEL")).trim();
                        if (FD_LEVEL.equals("4")) {
                            Critical += 1;
                        } else if (FD_LEVEL.equals("3")) {
                            High += 1;
                        } else if (FD_LEVEL.equals("2")) {
                            Medium += 1;
                        } else if (FD_LEVEL.equals("1")) {
                            Low += 1;
                        }

                        dbObjParams.clear();
                        dbObjParams.put("FD_FPATH", fprDetailMap.get("FD_FPATH"));
                        dbObjParams.put("FD_FNAME", fprDetailMap.get("FD_FNAME"));
                        dbObjParams.put("FD_LINENO", fprDetailMap.get("FD_LINENO"));
                        dbObjParams.put("FD_CODE", fprDetailMap.get("FD_CODE"));
                        dbObjParams.put("FD_ABSTRACT", fprDetailMap.get("FD_ABSTRACT"));
                        dbObjParams.put("FD_ANALYSISIID", fprDetailMap.get("FD_ANALYSISIID"));
                        dbObjParams.put("FD_LEVEL", FD_LEVEL);
                        dbObjParams.put("FL_ID", FL_ID);
                        dbObjParams.put("CATE_ID", fprDetailMap.get("CATE_ID"));
                        dbObjParams.put("B_ID", B_ID);
                        dbObjParams.put("U_ID", U_ID);
                        dbObjParams.put("PROJECT_ID", PROJECT_ID);
                        analysisRequestService.insertAnalysisResultToTBFPRDETAIL(dbObjParams);
                    }
                    analysisRequestService.updateFprDetail();

                    //	--	TB_FILEHASH INSERT

                    Iterator<File> fileListIter = fileList.iterator();
                    while (fileListIter.hasNext()) {
                        File f = fileListIter.next();
                        if (!CommonUtils.isFileExt(ObjectUtils.toString(f).trim())) {
                            fileListIter.remove();
                        } else if (f.isDirectory()) {
                            fileListIter.remove();
                        }
                    }

                    File subStrDir = new File(destDir, FilenameUtils.getBaseName(mFile.getName()));

                    // file \r remove
                    FileReader fr = null;
                    BufferedReader br = null;
                    BufferedWriter bw = null;

                    java.util.Date date = new java.util.Date();
                    SimpleDateFormat smf = new SimpleDateFormat("yyyyMMddHHmmss");
                    String nowDate = smf.format(date);

                    File dir = new File(CommonUtils.filterFilePath(MANAGEMENT_UNIXHASHDIR), nowDate);

                    if (!dir.exists()) {
                        dir.mkdirs();
                    }

                    for (File f : fileList) {
                        if (f != null) {
                            File chFile = new File(dir, f.getName());
                            dbObjParams.clear();
                            try {
                                fr = new FileReader(f);
                                br = new BufferedReader(fr);
                                bw = new BufferedWriter(new FileWriter(chFile));
                                String read = null;
                                while ((read = br.readLine()) != null) {
                                    //read = read.replaceAll("//r", "");
                                    bw.write(read);
                                    bw.write("\n");
                                }
                                bw.flush();


                                // 예외 파일 처리
                                String FD_NAME = ObjectUtils.toString(f.getName()).trim().toLowerCase();

                                if( isSuppressFile(FD_NAME))
                                {
                                    continue;
                                }

                                // 상대경로처리
                                String[] strArr = f.getPath().substring(subStrDir.getPath().length() + 1, f.getPath().length()).split("/");
                                int strArrLen = strArr.length;
                                String REL_FPATH = "";
                                if(strArrLen >=2 ){
                                    REL_FPATH = "/" + strArr[strArrLen-2] + "/" + strArr[strArrLen-1];
                                }else{
                                    REL_FPATH = f.getPath().substring(subStrDir.getPath().length() + 1, f.getPath().length());
                                }


                                dbObjParams.put("FH_FPATH", REL_FPATH);
                                dbObjParams.put("FH_FNAME", ObjectUtils.toString(f.getName()).trim());
                                dbObjParams.put("FH_FHASH", CommonUtils.getFileHashSHA256(ObjectUtils.toString(f).trim()));
                                dbObjParams.put("B_ID", B_ID);
                                dbObjParams.put("U_ID", U_ID);
                                dbObjParams.put("FL_ID", FL_ID);
                                analysisRequestService.insertFileHash(dbObjParams);

                                dbObjParams.clear();

                            } catch (FileNotFoundException e) {
                                logger.error("FileNotFoundException : " + e);
                            } catch (IOException e) {
                                logger.error("BufferedWriter Write IOException : " + e);
                            } finally {
                                try {
                                    if (bw != null) {
                                        bw.close();
                                    }
                                    if (br != null) {
                                        br.close();
                                    }
                                    if (fr != null) {
                                        fr.close();
                                    }
                                } catch (IOException e) {
                                    logger.error("BufferedReader&&FileReader Close IOException : " + e);
                                }
                            }

                        }
                    }

                    /** 여기서 부터 FD_FHASH 기록을 위한 비교 로직 start**/
                    HashMap<String,String> fileHashMap = new HashMap<>();
                    ArrayList<HashMap<String,Object>> fileHashList = analysisRequestService.selectFileHashListByFlId(FL_ID);
                    for(HashMap<String,Object> fileHashTableData : fileHashList){
                        String fhFPath = ObjectUtils.toString(fileHashTableData.get("FH_FPATH")).trim();
                        String fhFHash = ObjectUtils.toString(fileHashTableData.get("FH_FHASH")).trim();
                        if(fhFPath.contains("\\")){
                            fhFPath = fhFPath.replace("\\","/");
                        }
                        fileHashMap.put(fhFPath,fhFHash);
                    }

                    ArrayList<HashMap<String, Object>> fprDetailListByFlId = analysisRequestService.selectFprDetailListByFlId(FL_ID);

                    for(HashMap<String,Object> fprDetailMap : fprDetailListByFlId){
                        String fdFName = ObjectUtils.toString(fprDetailMap.get("FD_FNAME")).trim();
                        String fdFPath = ObjectUtils.toString(fprDetailMap.get("FD_FPATH")).trim();
                        String bestMatchingPath = null;
                        int maxLCSLength = 0;

                        for (String fhFPath : fileHashMap.keySet()) {
                            int lcsLength = CommonUtils.findLCS(fhFPath, fdFPath);
                            if (lcsLength > maxLCSLength || (lcsLength == maxLCSLength && fhFPath.length() < (bestMatchingPath == null ? Integer.MAX_VALUE : bestMatchingPath.length()))) {
                                maxLCSLength = lcsLength;
                                bestMatchingPath = fhFPath;
                            }
                        }

                        if (bestMatchingPath != null) {
                            String fhFHash = fileHashMap.get(bestMatchingPath);

                            dbObjParams.clear();
                            dbObjParams.put("FD_FHASH", fhFHash);
                            dbObjParams.put("FD_FNAME", fdFName);
                            dbObjParams.put("FD_FPATH", fdFPath);
                            dbObjParams.put("FL_ID", FL_ID);

                            analysisRequestService.updateFprdetailFilehash(dbObjParams);
                        }
                    }
                    /** 여기서 부터 FD_FHASH 기록을 위한 비교 로직 end **/

                    //	XLSX 파일 생성
                    //	destDir
                    File xlsxFile = null;

                    //	--	TB_FPRLIST UPDATE (FL_ID)
                    dbObjParams.clear();
                    dbObjParams.put("FL_FPRNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(fprFile).trim()));
                    dbObjParams.put("FL_XMLNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(xmlFile).trim()));
                    dbObjParams.put("FL_PDFNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(pdfFile).trim()));
                    dbObjParams.put("FL_XLSXNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(xlsxFile).trim()));
                    dbObjParams.put("FL_NFILE", xmlParser.getFileCount());
                    dbObjParams.put("FL_LOC", xmlParser.getLinesOfCode());
                    dbObjParams.put("FL_CRITICALCNT", Critical);
                    dbObjParams.put("FL_HIGHCNT", High);
                    dbObjParams.put("FL_MEDIUMCNT", Medium);
                    dbObjParams.put("FL_LOWCNT", Low);
                    dbObjParams.put("FL_ID", FL_ID);

                    if (dbObjParams.get("FL_NFILE").equals(""))
                        dbObjParams.put("FL_NFILE", 0);
                    if (dbObjParams.get("FL_LOC").equals(""))
                        dbObjParams.put("FL_LOC", 0);

                    analysisRequestService.updateFPRListAnalysisResults(dbObjParams);

                    //	TB_build filelist 업데이트

                    //  로직추가 필요

                    dbObjParams.clear();
                    dbObjParams.put("B_FILELIST", jObj.toJSONString());
                    dbObjParams.put("B_FILELISTCNT", 1);
                    if (B_IIDLIST.size() > 0) {
                        dbObjParams.put("B_IIDLIST", B_IIDLIST.toJSONString());
                    } else {
                        dbObjParams.put("B_IIDLIST", "");
                    }
                    dbObjParams.put("B_ID", B_ID);
                    if (Critical == 0 && High == 0 && Medium == 0 && Low == 0) {
                        //	Critical, High, Medium, Low = 0 일 경우 해당 B_BID 는 더 이상 사용 불가능
                        dbObjParams.put("B_USEYN", "N");
                    } else {
                        dbObjParams.put("B_USEYN", "Y");
                    }
                    analysisRequestService.updateBuild(dbObjParams);

                    //	분석 완료
                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    analysisRequestService.updateFPRListCompleteAnalysis(dbObjParams);

                    logger.info("AnalysisSCA END !!");

                    logger.info("일반 예외처리 연동 시작 !!");
                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    analysisRequestService.updateFPRListCompleteAnalysis(dbObjParams);
                    analysisRequestService.updateSuppressed(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_LEVEL", "4");
                    dbObjParams.put("FD_SUPPRESS", "0");
                    int CriticalCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_LEVEL", "3");
                    dbObjParams.put("FD_SUPPRESS", "0");
                    int HighCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_LEVEL", "2");
                    dbObjParams.put("FD_SUPPRESS", "0");
                    int MediumCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_LEVEL", "1");
                    dbObjParams.put("FD_SUPPRESS", "0");
                    int LowCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FL_CRITICALCNT", Integer.valueOf(CriticalCnt));
                    dbObjParams.put("FL_HIGHCNT", Integer.valueOf(HighCnt));
                    dbObjParams.put("FL_MEDIUMCNT", Integer.valueOf(MediumCnt));
                    dbObjParams.put("FL_LOWCNT", Integer.valueOf(LowCnt));
                    analysisResultsDetailService.updateLevelCnt(dbObjParams);
                    if ((CriticalCnt == 0) && (HighCnt == 0) && (MediumCnt == 0) && (LowCnt == 0)) {
                        dbObjParams.clear();
                        dbObjParams.put("B_USEYN", "N");
                        dbObjParams.put("FL_ID", FL_ID);
                        analysisResultsDetailService.updateBuildUseYN(dbObjParams);
                    } else {
                        dbObjParams.clear();
                        dbObjParams.put("B_USEYN", "Y");
                        dbObjParams.put("FL_ID", FL_ID);
                        analysisResultsDetailService.updateBuildUseYN(dbObjParams);
                    }

                    // 모든 작업 종료 후 파일 압축
                    cu.zip(fileList, saveFile, "UTF-8");

                }
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }



        jObj.put("msg","mbs File Analysis End");

        return jObj;

    }

    @RequestMapping(value="/api/analyses/results",method = RequestMethod.POST)
    public JSONObject junsuAnalysisResult(final MultipartHttpServletRequest request) {
        final JSONObject jObj = new JSONObject();

        logger.info("api analyses result ( xml ) requested");

       try{
           final String buildId = request.getParameter("buildId");

           final MultipartFile xmlFile = request.getFile("file");
           final String xmlFilePath = PropVO.SECUREBOARD_MANAGEMENT_JUNSUBASEDIR + File.separator + buildId + File.separator + xmlFile.getOriginalFilename();
           final File convertedXmlFile = new File(xmlFilePath);
           xmlFile.transferTo(convertedXmlFile);

           if(xmlFile == null || xmlFile.isEmpty()){
               jObj.put("status", "error");
               jObj.put("message", "파일이 업로드되지 않았습니다.");
               return jObj;
           }

           final HashMap<String,Object> dbObjParams = new HashMap<>();

           // TB_BUILD INSERT
           final String projectName = request.getParameter("projectName");
           final String projectId = pipeLineService.findProjectIdByProjectName(projectName);
           final String bTitle = "[전수] "+projectName;
           final String buildType = "1";
           final String uId = "1";
           dbObjParams.put("B_BUILDID", buildId);
           dbObjParams.put("B_TITLE", bTitle);
           dbObjParams.put("B_BUILDTYPE", buildType);
           dbObjParams.put("U_ID", uId);
           dbObjParams.put("PROJECT_ID", projectId);
           analysisRequestService.insertBuildID(dbObjParams);

           dbObjParams.clear();
           dbObjParams.put("B_BUILDID", buildId);
           HashMap<String, Object> buildInfo = analysisRequestService.selectBID(dbObjParams);
           final String bId = ObjectUtils.toString(buildInfo.get("B_ID")).trim();

           // TB_FPRLIST 에 저장 후, FL_ID 가져오기
           dbObjParams.clear();
           dbObjParams.put("U_ID", uId);
           dbObjParams.put("B_ID", bId);
           dbObjParams.put("B_BUILDID", buildId);
           dbObjParams.put("B_BUILDTYPE", buildType);
           dbObjParams.put("FL_FPATH", "");

           dbObjParams.put("FL_ANALYSISTYPE", "9"); // 9 = 전수분석 api
           dbObjParams.put("PROJECT_ID", projectId);

           final HashMap<String,Object> fprInfo = analysisRequestService.insertJunsuFPRListAnalysisRequest(dbObjParams);
           final String FL_ID = ObjectUtils.toString(fprInfo.get("J_FL_ID")).trim();

           final SecureBoardSAXParser xmlParser = new SecureBoardSAXParser(ObjectUtils.toString(convertedXmlFile).trim());
           xmlParser.parse();

           // Category Insert
           final HashMap<String,HashMap<String,Object>> categoryInfoList = xmlParser.getCategoryInfoList();
           final HashMap<String,HashMap<String,Object>> dbCategoryMap = new HashMap<>();
           final ArrayList<HashMap<String,Object>> cateList = analysisRequestService.selectJunsuCategoryList();

           cateList.forEach(
                   (dbCategory) -> dbCategoryMap.put(ObjectUtils.toString(dbCategory.get("J_CATEGORY_HASH")).trim(), dbCategory)
           );

           categoryInfoList.keySet().forEach((categoryKey) -> {
                    final HashMap<String,Object> category = categoryInfoList.get(categoryKey);
                    final HashMap<String,Object> dbCategory = dbCategoryMap.get(categoryKey);
               if (dbCategoryMap.containsKey(categoryKey)) {
                   if (!dbCategory.get("J_RECOMMEND_HASH").equals(category.get("RECOMMEND_HASH")) ||
                           !dbCategory.get("J_EXPLANATION_HASH").equals(category.get("EXPLANATION_HASH")) ||
                           !dbCategory.get("J_TIPS_HASH").equals(category.get("TIPS_HASH"))) {

                       analysisRequestService.updateCategory(category);
                       categoryInfoList.get(categoryKey).put("J_CATE_ID", dbCategory.get("J_CATE_ID"));
                   } else {
                       categoryInfoList.get(categoryKey).put("J_CATE_ID", dbCategory.get("J_CATE_ID"));
                   }
               } else {
                   analysisRequestService.insertCategory(categoryInfoList.get(categoryKey));
               }
           });

           // FprDetail Insert
           int critical = 0;
           int high = 0;
           int medium = 0;
           int low = 0;
           final ArrayList<HashMap<String,Object>> fprDetailList = xmlParser.getFprDetailList();

           for (HashMap<String, Object> fprDetailMap : fprDetailList) {

               final String fdName = ObjectUtils.toString(fprDetailMap.get("FD_FNAME")).trim().toLowerCase();
               if( isSuppressFile(fdName))
               {
                   continue;
               }

               fprDetailMap.put("CATE_ID", categoryInfoList.get(fprDetailMap.get("CATEGORYHASH")).get("J_CATE_ID"));
               String FD_LEVEL = ObjectUtils.toString(fprDetailMap.get("FD_LEVEL")).trim();
               if (FD_LEVEL.equals("4")) {
                   critical += 1;
               } else if (FD_LEVEL.equals("3")) {
                   high += 1;
               } else if (FD_LEVEL.equals("2")) {
                   medium += 1;
               } else if (FD_LEVEL.equals("1")) {
                   low += 1;
               }

               dbObjParams.clear();
               dbObjParams.put("FD_FPATH", fprDetailMap.get("FD_FPATH"));
               dbObjParams.put("FD_FNAME", fprDetailMap.get("FD_FNAME"));
               dbObjParams.put("FD_LINENO", fprDetailMap.get("FD_LINENO"));
               dbObjParams.put("FD_CODE", fprDetailMap.get("FD_CODE"));
               dbObjParams.put("FD_ABSTRACT", fprDetailMap.get("FD_ABSTRACT"));
               dbObjParams.put("FD_ANALYSISIID", fprDetailMap.get("FD_ANALYSISIID"));
               dbObjParams.put("FD_LEVEL", FD_LEVEL);
               dbObjParams.put("FL_ID", FL_ID);
               dbObjParams.put("CATE_ID", fprDetailMap.get("CATE_ID"));
               dbObjParams.put("B_ID", bId);
               dbObjParams.put("U_ID", uId);
               dbObjParams.put("PROJECT_ID", projectId);
               analysisRequestService.insertAnalysisResultToTBJunsuFPRDETAIL(dbObjParams);
           }
           analysisRequestService.updateJunsuFprDetail();

           //	--	TB_FPRLIST UPDATE (FL_ID)
           dbObjParams.clear();
           String dbFprName = ObjectUtils.toString(convertedXmlFile).trim().replace(".xml",".fpr");
           String dbPdfName = ObjectUtils.toString(convertedXmlFile).trim().replace(".xml",".pdf");
           String dbXlsxName = ObjectUtils.toString(convertedXmlFile).trim().replace(".xml",".xlsx");
           dbObjParams.put("FL_FPRNAME", CommonUtils.getEncodeBase64(dbFprName));
           dbObjParams.put("FL_XMLNAME", CommonUtils.getEncodeBase64(ObjectUtils.toString(convertedXmlFile).trim()));
           dbObjParams.put("FL_PDFNAME", CommonUtils.getEncodeBase64(dbPdfName));
           dbObjParams.put("FL_XLSXNAME", CommonUtils.getEncodeBase64(dbXlsxName));
           dbObjParams.put("FL_NFILE", xmlParser.getFileCount());
           dbObjParams.put("FL_LOC", xmlParser.getLinesOfCode());
           dbObjParams.put("FL_CRITICALCNT", Integer.valueOf(critical));
           dbObjParams.put("FL_HIGHCNT", Integer.valueOf(high));
           dbObjParams.put("FL_MEDIUMCNT", Integer.valueOf(medium));
           dbObjParams.put("FL_LOWCNT", Integer.valueOf(low));
           dbObjParams.put("FL_ID", FL_ID);

           if (dbObjParams.get("FL_NFILE").equals(""))
               dbObjParams.put("FL_NFILE", 0);
           if (dbObjParams.get("FL_LOC").equals(""))
               dbObjParams.put("FL_LOC", 0);

           analysisRequestService.updateJunsuFPRListAnalysisResults(dbObjParams);

            //	분석 완료
           dbObjParams.clear();
           dbObjParams.put("FL_ID", FL_ID);
           analysisRequestService.updateJunsuFPRListCompleteAnalysis(dbObjParams);
           logger.info("JunsuAnalysisSCA END !!");

           logger.info("전수 예외처리 연동 시작 !!");
           dbObjParams.clear();
           dbObjParams.put("FL_ID", FL_ID);
           analysisRequestService.updateJunsuSuppressed(dbObjParams);

           dbObjParams.clear();
           dbObjParams.put("FL_ID", FL_ID);
           dbObjParams.put("FD_LEVEL", "4");
           dbObjParams.put("FD_SUPPRESS", "0");
           int CriticalCnt = analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);

           dbObjParams.clear();
           dbObjParams.put("FL_ID", FL_ID);
           dbObjParams.put("FD_LEVEL", "3");
           dbObjParams.put("FD_SUPPRESS", "0");
           int HighCnt = analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);

           dbObjParams.clear();
           dbObjParams.put("FL_ID", FL_ID);
           dbObjParams.put("FD_LEVEL", "2");
           dbObjParams.put("FD_SUPPRESS", "0");
           int MediumCnt = analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);

           dbObjParams.clear();
           dbObjParams.put("FL_ID", FL_ID);
           dbObjParams.put("FD_LEVEL", "1");
           dbObjParams.put("FD_SUPPRESS", "0");
           int LowCnt = analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);

           dbObjParams.clear();
           dbObjParams.put("FL_ID", FL_ID);
           dbObjParams.put("FL_CRITICALCNT", Integer.valueOf(CriticalCnt));
           dbObjParams.put("FL_HIGHCNT", Integer.valueOf(HighCnt));
           dbObjParams.put("FL_MEDIUMCNT", Integer.valueOf(MediumCnt));
           dbObjParams.put("FL_LOWCNT", Integer.valueOf(LowCnt));
           analysisResultsDetailService.updateJunsuLevelCnt(dbObjParams);
           if ((CriticalCnt == 0) && (HighCnt == 0) && (MediumCnt == 0) && (LowCnt == 0)) {
               dbObjParams.clear();
               dbObjParams.put("B_USEYN", "N");
               dbObjParams.put("FL_ID", FL_ID);
               analysisResultsDetailService.updateJunsuBuildUseYN(dbObjParams);
           } else {
               dbObjParams.clear();
               dbObjParams.put("B_USEYN", "Y");
               dbObjParams.put("FL_ID", FL_ID);
               analysisResultsDetailService.updateJunsuBuildUseYN(dbObjParams);
           }

       }catch (Exception e){
           logger.error("xml file parsing error .. : " + e.getMessage());
       }
        jObj.put("msg","분석 등록 종료");
        return jObj;
    }

    @RequestMapping(value="/PipeLineAnalysis/scm",method = RequestMethod.POST)
    public JSONObject pipeLineAnalysisSCM(MultipartHttpServletRequest req, @RequestParam HashMap<String , Object> params, @RequestParam("file") MultipartFile[] file) throws IOException {
        // 리턴객체 생성
        JSONObject jObj = new JSONObject();
        // 히스토리 기록 객체 생성
        String API_TYPE = "PipeLineAnalysis";
        String REQUEST_TEXT = "";
        String RESPONSE_TEXT = "";
        String RESULT = "";
        String REQUEST_DATE = CommonUtils.getNowTimeStamp();

        REQUEST_TEXT = "USER_ID : { " + ObjectUtils.toString(params.get("USER_ID")).trim() + " } ";
        REQUEST_TEXT += "PROJECT_NAME : { " + ObjectUtils.toString(params.get("PROJECT_NAME")).trim() + " } ";
        REQUEST_TEXT += "FILE_COUNT : { " + file.length +" } ";
        REQUEST_TEXT += "FILE_NAME : { ";
        for(MultipartFile mfile : file){
            REQUEST_TEXT += mfile.getOriginalFilename();
        }
        REQUEST_TEXT += " } ";


        // 파라미터 검증
        boolean isWrongParams = pipeLineService.verifyParams(params);

        // 파라미터 비정상
        if(isWrongParams == false){
            jObj.put("code","9999");
            jObj.put("message","파라미터가 비정상적입니다.");
            jObj.put("params",params.toString());
            RESPONSE_TEXT = jObj.toString();
            RESULT = "9999";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
            return jObj;
        }

        // 분석요청 유저 LastLoginTime 갱신
        pipeLineService.updateUserLoginTime(params);


        // 파일 검증
        boolean isFileExist = isFileExist(file);

        // 파일 비정상
        if(isFileExist == false){
            jObj.put("code","9999");
            jObj.put("message","파일이 존재하지않거나 분석불가능한 확장자로만 이루어져있습니다.");
            jObj.put("params",params.toString());
            RESPONSE_TEXT = jObj.toString();
            RESULT = "9999";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
            return jObj;
        }

        // 분석여부체크
        boolean isAnalysis = pipeLineService.verifyAnalysis(file);

        // 취약점 존재여부 체크 , 기본값 0
        int isWeakness = 0;

        // 분석완료일경우
        if(isAnalysis == true){

            //취약점 없음 1 , 취약점 하나라도 존재 2
            isWeakness = pipeLineService.verifyWeakness(file);

        }

        // 취약점 없을경우
        if(isWeakness == 1){

            jObj.put("code","0000");
            jObj.put("message","취약점이 존재하지 않습니다.");
            jObj.put("params",params.toString());
            RESPONSE_TEXT = jObj.toString();
            RESULT = "0000";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
            return jObj;

        }

        // 취약점 있을경우
        if(isWeakness == 2){

            //실패
            jObj.put("code","9999");
            jObj.put("message","취약점이 존재하는 파일이 있습니다.");
            jObj.put("params",params.toString());
            RESPONSE_TEXT = jObj.toString();
            RESULT = "9999";
            saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
            return jObj;

        }

        // 분석한적이 없는 파일이 존재하지만, 해당파일이 분석불가능하고, 나머지파일은 모두 취약점이 없을경우
        if(isAnalysis == false){

            int unAnalyizableFileCnt = 0;
            for(MultipartFile mFile : file){
                boolean isFileExt = CommonUtils.isFileExt(mFile.getOriginalFilename());
                if(isFileExt == false) { unAnalyizableFileCnt++; }
            }

            if(unAnalyizableFileCnt > 0){

                logger.info("분석불가능한 파일이 존재합니다.");
                logger.info("분석안한파일이 있을 경우 분석 진행 \n 분석안한 파일이 없을경우 0000 리턴");
                boolean isAnalyizableFileExist = pipeLineService.isAnalyizableFileExist(file);

                //
                if(isAnalyizableFileExist == false){
                    jObj.put("code","0000");
                    jObj.put("message","취약점이 존재하지 않습니다.");
                    jObj.put("params",params.toString());
                    RESPONSE_TEXT = jObj.toString();
                    RESULT = "0000";
                    saveLog(API_TYPE,REQUEST_TEXT,RESPONSE_TEXT,RESULT,REQUEST_DATE);
                    return jObj;
                }
            }
        }

        // 분석시작
        try {

            // 사용 변수 선언
            //String PROJECT_ID = ObjectUtils.toString(params.get("PROJECT_ID")).trim();
//            String PROJECT_ID = "24";                                // 하나은행 공통 PROJECT_ID
            String PROJECT_NAME = ObjectUtils.toString(params.get("PROJECT_NAME")).trim();
            String PROJECT_ID = getProjectIdByParams(PROJECT_NAME);
            String USER_ID = ObjectUtils.toString(params.get("USER_ID")).trim();
            String SECUREBOARD_IP = PropVO.SECUREBOARD_MANAGEMENT_ADDRESS;
            String SECUREBOARD_PORT = PropVO.SECUREBOARD_MANAGEMENT_PORT;

            logger.info("PROJECT_ID : " + PROJECT_ID);
            logger.info("PROJECT_NAME : " + PROJECT_NAME);
            logger.info("USER_ID : " + USER_ID);
            logger.info("SECUREBOARD_IP : " + SECUREBOARD_IP);
            logger.info("SECUREBOARD_PORT : " + SECUREBOARD_PORT);

            // http 통신객체 생성
            HttpClientUtil hcu = new HttpClientUtil();

            // FortifyID 생성 URL
            String POST_URL = "http://"+ SECUREBOARD_IP +":"+ SECUREBOARD_PORT +"/SecureBoard/PipeLine/createPipeFortifyID";
            String TITLE = "["+PROJECT_NAME+"]"+" ( " + CommonUtils.getNowTimeStamp()+" ) "+USER_ID;

            // http 통신 Date Transfer Object 생성
            HashMap<String, Object> httpParams = new HashMap<String, Object>();

            // Transfer Object params put
            httpParams.put("fortifyTitle", TITLE);
            httpParams.put("fortifyType", "0");
            httpParams.put("ID", USER_ID);
            httpParams.put("projectId", PROJECT_ID);

            logger.info("[" + PROJECT_ID + "] httpParams : " + httpParams);

            String FORTIFY_ID = "";
            String FORTIFY_USER_ID = "";

            try{
                // FortifyID 생성
                JSONObject resultJObj = hcu.sendPostForBatch(POST_URL, httpParams);

                FORTIFY_ID = ObjectUtils.toString(resultJObj.get("fortifyID")).trim();
                FORTIFY_USER_ID = ObjectUtils.toString(resultJObj.get("fortifyIDUser")).trim();

            }catch (Exception e){

                logger.error("[" + PROJECT_ID + "] " + e.getMessage());

            }

            logger.info("[" + PROJECT_ID + "] FORTIFY_ID : " + FORTIFY_ID);
            logger.info("[" + PROJECT_ID + "] FORTIFY_USER_ID : " + FORTIFY_USER_ID);

            // MultipartFile 저장

            String BASEDIR = PropVO.SECUREBOARD_MANAGEMENT_BASEDIR;
            File dir = new File(BASEDIR+"/PIPELINE/"+FORTIFY_ID);
            if(!dir.isDirectory()){
                dir.mkdirs();
            }
            for(MultipartFile mFile : file){

                String UUID = CommonUtils.getRandomString();
                File UUIDDir = new File(dir+"/"+UUID);
                UUIDDir.mkdirs();

                String fullPath = dir.getPath()+"/"+mFile.getOriginalFilename();

                byte[] fileData = mFile.getBytes();
                FileOutputStream fos = new FileOutputStream(fullPath);
                fos.write(fileData);

                if(fos != null){
                    fos.close();
                }

            }

            // 파일 검증
            ArrayList<File> fileList = new ArrayList<>();

            CommonUtils.findSubFiles(dir,fileList);

            // 압축파일이 없을 경우

            String sourceFileName = "";

            if( fileList.isEmpty() ){

                jObj.put("code","9999");
                jObj.put("message", "압축파일이 존재하지않습니다.");
                jObj.put("params",params.toString());
                return jObj;

            }else{

                //	리스트에서 중복 데이터 제거
                //	분석가능 파일만 다시 리스트에 남기기
                Iterator<File> fileListIter = fileList.iterator();
                while(fileListIter.hasNext()){

                    File f = fileListIter.next();
                    logger.info(ObjectUtils.toString(f).trim());

                }

                // 분석가능한 파일이 존재할경 우
                if(fileList.size() > 0) {

                    // zip파일 생성
                    sourceFileName = dir.getPath() + "/fortify" + CommonUtils.getNowBatchDate() + ".zip";

                    File zipfile = new File(sourceFileName);

                    CompressionUtil cu = new CompressionUtil();
                    boolean isCompress = cu.zip(fileList, zipfile, "UTF-8");

                    // 압축 실패할 경우
                    if(!isCompress){

                        jObj.put("code","9999");
                        jObj.put("message", "압축실패");
                        jObj.put("params",params.toString());
                        return jObj;


                    }

                }
                // 분석가능한 파일이 존재하지 않을 경우
                else{

                    jObj.put("code","9999");
                    jObj.put("message", "분석가능한 파일이 없습니다.");
                    jObj.put("params",params.toString());
                    return jObj;

                }

            }

            // 파일전송 시작

            POST_URL = "http://"+ SECUREBOARD_IP +":"+ SECUREBOARD_PORT +"/SecureBoard/AnalysisRequest/requestPipeLineAnalysisFileUpload";

            httpParams.clear();

            httpParams.put("finalFortifyID", FORTIFY_ID);
            httpParams.put("finalFortifyType", "0");
            httpParams.put("ID", USER_ID);
            httpParams.put("POSTFILE", sourceFileName);
            httpParams.put("projectId", PROJECT_ID);

            logger.info("[" + PROJECT_ID + "] httpParams : " + httpParams);

            // 쓰레드 분리

            PipeLineWorker worker = new PipeLineWorker();
            worker.setPOST_URL(POST_URL);
            worker.setHttpParams(httpParams);
            worker.start();

            // 요청 후, while문을 돌면서 완료될때까지 기다림.
            String analysisStatusUrl = "http://" + SECUREBOARD_IP + ":" + SECUREBOARD_PORT + "/SecureBoardAPI/analysis/analysisStatus";
            Map<String, Object> analysisStatusRequestModel = new HashMap<>();
            analysisStatusRequestModel.put("analysisID", FORTIFY_ID);

            String statusCode = "0000";
            int maxRetries = 30;
            int retryCount = 0;

            while ("0000".equals(statusCode) && retryCount < maxRetries) {
                try {
                    Map<String, Object> response = sendPostRequest(analysisStatusUrl, analysisStatusRequestModel);

                    if (response.containsKey("code")) {
                        statusCode = (String) response.get("code");

                        logger.info("[" + PROJECT_ID + "] Analysis status: " + statusCode);

                        if (!"0000".equals(statusCode)) {
                            logger.info("[" + PROJECT_ID + "] Analysis completed or error occurred. Status: " + statusCode);
                            break;
                        }

                        if ("Y".equals((String) response.get("analysisStatus"))){
                            logger.info("[" + PROJECT_ID + "] Analysis completed. statusCode : " + statusCode);
                            logger.info("[" + PROJECT_ID + "] Analysis completed. analysisStatus : " + response.get("analysisStatus"));
                            return compatibility(params,file);
                        }
                    } else {
                        logger.warn("[" + PROJECT_ID + "] Unexpected response format: " + response.toString());
                    }

                    Thread.sleep(20000);
                    retryCount++;
                } catch (InterruptedException e) {
                    logger.error("[" + PROJECT_ID + "] Thread interrupted: " + e.getMessage());
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.error("[" + PROJECT_ID + "] Error checking analysis status: " + e.getMessage());
                    break;
                }
            }

            if (retryCount >= maxRetries) {
                logger.warn("[" + PROJECT_ID + "] Analysis status check timed out after " + maxRetries + " attempts");
            }

            if ("0000".equals(statusCode)) {
                logger.info("[" + PROJECT_ID + "] Analysis is still in progress");
            } else {
                logger.info("[" + PROJECT_ID + "] Analysis completed with status code: " + statusCode);
            }


        }catch(Exception e){

            logger.error(e.getMessage());

        }

        // 리턴

        logger.info("Analysis is now on process");

        return jObj;
    }


    private Map<String, Object> sendPostRequest(String url, Map<String, Object> requestBody) {
        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<String> responseEntity = restTemplate.postForEntity(url, request, String.class);
            String responseBody = responseEntity.getBody();

            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(responseBody, Map.class);
        } catch (Exception e) {
            logger.error("Error sending POST request to   " + url + ": " + e.getMessage());
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("status", "error");
            errorResponse.put("message", e.getMessage());
            return errorResponse;
        }
    }

//    private JSONObject compatibility(HashMap<String, Object> params, MultipartFile[] files) throws IOException {
//        String SECUREBOARD_IP = PropVO.SECUREBOARD_MANAGEMENT_ADDRESS;
//        String SECUREBOARD_PORT = PropVO.SECUREBOARD_MANAGEMENT_PORT;
//        String compatibilityUrl = "http://" + SECUREBOARD_IP + ":" + SECUREBOARD_PORT + "/SecureBoardAPI/analysis/compatibility";
//
//        RestTemplate restTemplate = new RestTemplate();
//        HttpHeaders headers = new HttpHeaders();
//        headers.setContentType(MediaType.APPLICATION_JSON);
//
//        AnalysisRequestModel requestModel = new AnalysisRequestModel();
//        requestModel.setCsrNo((String) params.get("csrNo"));
//        requestModel.setRequestDiv((String) params.get("requestDiv"));
//        requestModel.setUserID((String) params.get("userID"));
//        requestModel.setUserName((String) params.get("userName"));
//
//        List<AnalysisFileInfoModel> fileInfoModels = new ArrayList<>();
//        for (MultipartFile file : files) {
//            try {
//                logger.info("fileName : " + file.getOriginalFilename());
//
//                // 파일을 InputStream으로 읽고 해시 생성
//                InputStream inputStream = file.getInputStream();
//                byte[] fileBytes = IOUtils.toByteArray(inputStream);
//
//                // 바이트 배열을 SHA-256 해시로 변환하여 Base64로 인코딩
//                MessageDigest digest = MessageDigest.getInstance("SHA-256");
//                byte[] hashBytes = digest.digest(fileBytes);
//                String fileHash = Base64.getEncoder().encodeToString(hashBytes);
//
//                logger.info("fileHash : " + fileHash);
//
//                AnalysisFileInfoModel fileInfo = new AnalysisFileInfoModel();
//                fileInfo.setFileName(file.getOriginalFilename());
//                fileInfo.setFileDir("");
//                fileInfo.setFileHash(fileHash);
//                fileInfo.setProjectType("");
//                fileInfoModels.add(fileInfo);
//            } catch (Exception e) {
//                logger.error("Error processing file for hash: " + e.getMessage());
//            }
//        }
//        requestModel.setAnalysisFileInfoModels(fileInfoModels);
//        logger.info("compatibilityUrl : "+compatibilityUrl);
//        logger.info("requestModel : "+requestModel);
//        try {
//            ObjectMapper mapper = new ObjectMapper();
//            String jsonBody = mapper.writeValueAsString(requestModel);
//            logger.info("jsonBody : "+jsonBody);
//            HttpEntity<String> request = new HttpEntity<>(jsonBody, headers);
//            logger.info("request : "+request);
//            ResponseEntity<String> response = restTemplate.postForEntity(compatibilityUrl, request, String.class);
//            logger.info("response : "+response);
//            String responseBody = response.getBody();
//            logger.info("responseBody : "+responseBody);
//            // String을 Map으로 변환
//            Map<String, Object> responseMap = mapper.readValue(responseBody, new TypeReference<Map<String, Object>>() {});
//            logger.info("responseMap : "+responseMap);
//            // Map을 사용하여 JSONObject 생성
//            return new JSONObject(responseMap);
//        } catch (Exception e) {
//            logger.error("Error sending compatibility request: " + e.getMessage());
//            JSONObject errorResponse = new JSONObject();
//            errorResponse.put("status", "error");
//            errorResponse.put("message", e.getMessage());
//            return errorResponse;
//        }
//    }

    private String getProjectIdByParams(String systemNo){
        String PROJECT_ID = pipeLineService.getProjectIdByParams(systemNo);
        if(PROJECT_ID == null || PROJECT_ID.isEmpty()){
            return "1";
        }else{
            return PROJECT_ID;
        }
    }

    private JSONObject compatibility(HashMap<String, Object> params, MultipartFile[] files) throws IOException {
        String SECUREBOARD_IP = PropVO.SECUREBOARD_MANAGEMENT_ADDRESS;
        String SECUREBOARD_PORT = PropVO.SECUREBOARD_MANAGEMENT_PORT;
        String compatibilityUrl = "http://" + SECUREBOARD_IP + ":" + SECUREBOARD_PORT + "/SecureBoardAPI/analysis/compatibility";

        AnalysisRequestModel requestModel = new AnalysisRequestModel();
        requestModel.setCsrNo((String) params.get("csrNo"));
        requestModel.setRequestDiv((String) params.get("requestDiv"));
        requestModel.setUserID((String) params.get("userID"));
        requestModel.setUserName((String) params.get("userName"));

        List<AnalysisFileInfoModel> fileInfoModels = new ArrayList<>();
        for (MultipartFile file : files) {
            try{
                InputStream inputStream = file.getInputStream();
                byte[] fileBytes = IOUtils.toByteArray(inputStream);

                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] hashBytes = digest.digest(fileBytes);
                String fileHash = Base64.getEncoder().encodeToString(hashBytes);

                AnalysisFileInfoModel analysisFileInfoModel = new AnalysisFileInfoModel();
                analysisFileInfoModel.setFileName(file.getOriginalFilename());
                analysisFileInfoModel.setFileDir("");
                analysisFileInfoModel.setFileHash(fileHash);
                analysisFileInfoModel.setProjectType("");
                fileInfoModels.add(analysisFileInfoModel);
            } catch (NoSuchAlgorithmException e) {
                throw new RuntimeException(e);
            }
        }
        requestModel.setAnalysisFileInfoModels(fileInfoModels);

        try{
            CloseableHttpClient httpClient = HttpClients.createDefault();
            ObjectMapper objectMapper = new ObjectMapper();
            String jsonBody = objectMapper.writeValueAsString(requestModel);

            HttpPost httpPost = new HttpPost(compatibilityUrl);
            httpPost.setHeader("Content-Type", "application/json");
            httpPost.setEntity(new StringEntity(jsonBody));

            CloseableHttpResponse response = httpClient.execute(httpPost);
            String responseBody = EntityUtils.toString(response.getEntity(),StandardCharsets.UTF_8);

            Map<String,Object> responseMap = objectMapper.readValue(responseBody, new TypeReference<Map<String, Object>>() {});
            return new JSONObject(responseMap);
        }catch (Exception e){
            logger.error("Error sending compatibility request: " + e.getMessage());
            JSONObject errorResponse = new JSONObject();
            errorResponse.put("status", "error");
            errorResponse.put("message", e.getMessage());
            return errorResponse;
        }
    }

    private void insertProjectMemberBySystemNo(String systemNo,String userId){

        HashMap<String,Object> dbObjParam = new HashMap<>();
        dbObjParam.put("systemNo",systemNo);
        dbObjParam.put("userId",userId);

        HashMap<String,Object> userInfo = accountService.getUserInfo(userId);
        String AUTHLEVEL = ObjectUtils.toString(userInfo.get("AUTHLEVEL")).trim();
        System.out.println("userInfo : "+userInfo);
        System.out.println("AuthLevel : "+AUTHLEVEL);
        if("2".equals(AUTHLEVEL)){
            pipeLineService.insertProjectMemberBySystemNoAsLeader(dbObjParam);
        }else {
            pipeLineService.insertProjectMemberBySystemNo(dbObjParam);
        }

    }



}
