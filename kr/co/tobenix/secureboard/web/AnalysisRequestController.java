package kr.co.tobenix.secureboard.web;

import java.io.*;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import kr.co.tobenix.secureboard.core.analysis.AnalysisWorkQueue;
import kr.co.tobenix.secureboard.core.fortifySCA.RunProcessSCA;
import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.AnalysisRequestService;
import kr.co.tobenix.secureboard.service.AnalysisResultsDetailService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import kr.co.tobenix.secureboard.util.CompressionUtil;
import kr.co.tobenix.secureboard.service.AccountService;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;


/**
 * @Description	시큐어보드 > 분석요청
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class AnalysisRequestController {
	
	private final static Logger logger = Logger.getLogger(AnalysisRequestController.class);
	
	@Resource(name="analysisRequestService")
	private AnalysisRequestService analysisRequestService;

	@Resource(name="accountService")
	private AccountService accountService;
	
	private String MANAGEMENT_WEBBASEDIR = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_WEBBASEDIR); 
	private String MANAGEMENT_JUNSUBASEDIR = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_JUNSUBASEDIR);
	private String MANAGEMENT_PLUGINBASEDIR = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_PLUGINBASEDIR);

	private String getNowTimeStamp(Date d){
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		return ObjectUtils.toString(sdf.format(d));
	}

	private String getPreviousMonthTimeStamp(Date d){
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd 00:00:00");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		cal.add(Calendar.MONTH, -6);
		return ObjectUtils.toString(sdf.format(cal.getTime()));
	}
	
	public String returnBUILDTYPE(String B_BUILDTYPE){
		if(B_BUILDTYPE.equals("일반")){ B_BUILDTYPE = "0"; } 
		else if(B_BUILDTYPE.equals("전수")){ B_BUILDTYPE = "1"; } 
		else if(B_BUILDTYPE.equals("긴급")){ B_BUILDTYPE = "2"; } 
		else { B_BUILDTYPE = "0"; }
		
		return B_BUILDTYPE;
	}
	
//	public File returnWorkPath(String rootDir, String BuildID){
//		Date nowDateTime = new Date();
//
//		SimpleDateFormat dateSdf = new SimpleDateFormat("yyyy_MM_dd");
//		String nowDate = dateSdf.format(nowDateTime);
//
//		SimpleDateFormat timeSdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
//		String nowTime = timeSdf.format(nowDateTime);
//
//		File M_BASEDIR = new File(CommonUtils.filterFilePath(rootDir), BuildID);
//		File Temp_WORKDIR = new File(M_BASEDIR, nowDate);
//		File New_WORKDIR = new File(Temp_WORKDIR, nowTime);
//
//		return New_WORKDIR;
//	}

	public File returnWorkPath(final String rootDir, final String BuildID , final String U_ID){

		final String year = new SimpleDateFormat("yyyy").format(new Date());
		final String month = new SimpleDateFormat("MM").format(new Date());
		final String day = new SimpleDateFormat("dd").format(new Date());

		final String userId = accountService.getUserIdByUId(U_ID);

		return new File(CommonUtils.filterFilePath(rootDir),
				String.join(File.separator, year, month, day, userId, BuildID));

	}

	@RequestMapping(value="/AnalysisRequest")
	public String AnalysisRequest(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }
		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		
		//	파일 용량 설정 불러오기
//		String fileCapacity = ObjectUtils.toString(analysisRequestService.selectFileCapacity(null).get("VALUE")).trim();
//		model.addAttribute("fileCapacity", fileCapacity);

		ObjectMapper mapper = new ObjectMapper();
		ArrayList<HashMap<String, Object>> analysisConfigure = analysisRequestService.selectAnalysisConfigure();
		
		try {
			model.addAttribute("analysisConfigure", mapper.writeValueAsString(analysisConfigure));
		} catch (JsonProcessingException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}

		dbObjParams.clear();
		//	U_ID
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
        dbObjParams.put("USER_LEVEL", userLevel);

		ArrayList<HashMap<String, Object>> projectListRequest = new ArrayList<HashMap<String, Object>>();

		// 사용자권한
        switch (userLevel) {
            // 사용자
            case "0":
                dbObjParams.put("U_ID", UID);

				projectListRequest = analysisRequestService.selectProjectListByUIdRequest(UID);
                break;
            // 관리자
            case "1":

				projectListRequest = analysisRequestService.selectProjectListRequest();
                break;
            // 팀관리자
            case "2":
                dbObjParams.put("U_ID", UID);

				projectListRequest = analysisRequestService.selectProjectListByUIdRequest(UID);
                break;
        }

		model.addAttribute("projectListRequest", projectListRequest);
		String page = CommonUtils.getPage(req, "AnalysisRequest");
		return page;
	}

	@RequestMapping(value="/AnalysisRequestList")
	public String AnalysisRequestList(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }


		try
		{
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

			dbObjParams.clear();
			//	U_ID
			HttpSession session = req.getSession();
			String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
			String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
			dbObjParams.put("USER_LEVEL", userLevel);


			ArrayList<HashMap<String, Object>> projectList = new ArrayList<HashMap<String, Object>>();

			// 사용자권한
			switch (userLevel) {
				// 사용자
				case "0":
					dbObjParams.put("U_ID", UID);
					projectList = analysisRequestService.selectProjectListByUId(UID);
					break;
				// 관리자
				case "1":
					projectList = analysisRequestService.selectProjectList();
					break;
				// 팀관리자
				case "2":
					dbObjParams.put("U_ID", UID);
					projectList = analysisRequestService.selectProjectListByUId(UID);
					break;
			}

			// 취약점 ID
			String B_BUILDID = ObjectUtils.toString(params.get("searchFortifyID")).trim();
			if( !StringUtils.isEmpty(B_BUILDID)){
				dbObjParams.put("B_BUILDID", B_BUILDID);
				model.addAttribute("searchFortifyID", B_BUILDID);
			}

			// 조치상태
			String B_STATUS = ObjectUtils.toString(params.get("searchFortifySTATUS")).trim();
			if( !StringUtils.isEmpty(B_STATUS)){
				dbObjParams.put("B_STATUS", B_STATUS);
				model.addAttribute("searchFortifySTATUS", B_STATUS);
			}

			// 분석타입
			String B_BUILDTYPE = ObjectUtils.toString(params.get("searchFortifyType")).trim();
			if( !StringUtils.isEmpty(B_BUILDTYPE)){

				if( !"-".equals(B_BUILDTYPE))
				{
					dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
					model.addAttribute("searchFortifyType", B_BUILDTYPE);
				}


			}

			// 분석제목
			String B_TITLE = ObjectUtils.toString(params.get("searchFortifyTitle")).trim();
			if( !StringUtils.isEmpty(B_TITLE)){
				dbObjParams.put("B_TITLE", B_TITLE);
				model.addAttribute("searchFortifyTitle", B_TITLE);
			}

			// 프로젝트명
			String PROJECT_ID = ObjectUtils.toString(params.get("searchProjectId")).trim();
			if( !StringUtils.isEmpty(PROJECT_ID)){

				if( !"-".equals(PROJECT_ID))
				{
					dbObjParams.put("PROJECT_ID", PROJECT_ID);
					model.addAttribute("searchProjectId", PROJECT_ID);
				}



			}

			// 분석파일
			String B_FILELIST = ObjectUtils.toString(params.get("searchFortifyFileName")).trim();
			if( !StringUtils.isEmpty(B_FILELIST)){
				dbObjParams.put("B_FILELIST", B_FILELIST);
				model.addAttribute("searchFortifyFileName", B_FILELIST);
			}

			//	사용자이름
			String userName = ObjectUtils.toString(params.get("searchUserName")).trim();
			if( !StringUtils.isEmpty(userName)){
				dbObjParams.put("searchUserName", userName);
				model.addAttribute("searchUserName", userName);
			}
			//	파일해시
			String fileHash = ObjectUtils.toString(params.get("searchFileHash")).trim();
			if( !StringUtils.isEmpty(fileHash)){
				dbObjParams.put("searchFileHash", fileHash);
				model.addAttribute("searchFileHash", fileHash);
			}

			//	분석 날짜
			String sdate = ObjectUtils.toString(params.get("sdate")).trim();
			String edate = ObjectUtils.toString(params.get("edate")).trim();
			if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
				dbObjParams.put("sdate", sdate + " 00:00:00");
				model.addAttribute("sdate", sdate);
				dbObjParams.put("edate", edate + " 23:59:59");
				model.addAttribute("edate", edate);
			} else {
				Date d = new Date();
				dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
				dbObjParams.put("edate", getNowTimeStamp(d));
			}


			ArrayList<HashMap<String, Object>> fortifyIDList = analysisRequestService.selectFortifyIDList(dbObjParams);
			for(HashMap<String, Object> fortifyIDMap : fortifyIDList){

				String fileListStr = ObjectUtils.toString(fortifyIDMap.get("FILELIST")).trim();
				if(fileListStr.length() > 0){
					try {
						JSONObject jObj = new ObjectMapper().readValue(fileListStr, JSONObject.class);
						ArrayList<String> fileList = new ArrayList<String>(jObj.values());
						Collections.sort(fileList);
						fortifyIDMap.put("FILELIST", fileList);
					}
					catch (IOException e) { logger.error(e.getMessage());  }
				} else {
					fortifyIDMap.put("FILELIST", "");
				}
			}

			model.addAttribute("fortifyIDList", fortifyIDList);
			model.addAttribute("projectList", projectList);

			int currentPageNo = 1;
			if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
				currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
			}

			model.addAttribute("pageIndex", currentPageNo);
		}
		catch (Exception ex)
		{
			logger.error(ex.getMessage());
		}



		String page = CommonUtils.getPage(req, "AnalysisRequestList");

		return page;
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/createFortifyID", method=RequestMethod.POST)
	public JSONObject createFortifyID(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }
		
		//	빌드 아이디
		String B_BUILDID = CommonUtils.getRandomString();
		//	빌드 제목
		String B_TITLE = ObjectUtils.toString(params.get("fortifyTitle")).trim();
		//	빌드 타입(0:일반, 1:전수, 2:긴급)
		String B_BUILDTYPE = ObjectUtils.toString(params.get("fortifyType")).trim();
		//	U_ID
		HttpSession session = req.getSession();
		String U_ID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		
		String PROJECT_ID = ObjectUtils.toString(params.get("projectId")).trim();
		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("B_BUILDID", B_BUILDID);
		dbObjParams.put("B_TITLE", B_TITLE);
		dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
		dbObjParams.put("U_ID", U_ID);
		dbObjParams.put("PROJECT_ID", PROJECT_ID);
		//analysisRequestService.insertBuildID(dbObjParams);
		
		dbObjParams.clear();
		dbObjParams.put("U_ID", U_ID);
		String fortifyIDUser = ObjectUtils.toString(analysisRequestService.selectUser(dbObjParams).get("NAME"));

		// C Projcet 여부값 가져오기
		dbObjParams.clear();
		dbObjParams.put("PROJECT_ID", PROJECT_ID);
		String cProjectYn = ObjectUtils.toString(analysisRequestService.selectCprojectYn(dbObjParams).get("C_YN"));

		String projectName = ObjectUtils.toString(analysisRequestService.selectProjectName(dbObjParams).get("PROJECT_NAME"));

		JSONObject jObj = new JSONObject();
		jObj.put("fortifyID", B_BUILDID);
		jObj.put("fortifyIDUser", fortifyIDUser);
		jObj.put("cProjectYn", cProjectYn);
		jObj.put("projectName", projectName);

		return jObj;
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/showFileList", method=RequestMethod.POST)
	public JSONObject showFileList(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }
	
		//	빌드 아이디
		String B_BUILDID = ObjectUtils.toString(params.get("fortifyID")).trim();
		//	B_ID
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("B_BUILDID", B_BUILDID);
		String B_ID = ObjectUtils.toString(analysisRequestService.selectBID(dbObjParams).get("B_ID"));
		
		//	FL_ID
		dbObjParams.clear();
		dbObjParams.put("B_ID", B_ID);
		String FL_ID = ObjectUtils.toString(analysisRequestService.selectFLID(dbObjParams));
		dbObjParams.put("FL_ID", FL_ID);

		ArrayList<HashMap<String, Object>> showFileList = analysisRequestService.selectShowFileList(dbObjParams);
		String jArr = JSONArray.toJSONString(showFileList) ;
		
		JSONObject jObj = new JSONObject();
		jObj.put("result", jArr);
		return jObj;
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/junsuShowFileList", method=RequestMethod.POST)
	public JSONObject junsuShowFileList(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }
	
		//	빌드 아이디
		String B_BUILDID = ObjectUtils.toString(params.get("fortifyID")).trim();
		//	B_ID
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("B_BUILDID", B_BUILDID);
		String B_ID = ObjectUtils.toString(analysisRequestService.selectBID(dbObjParams).get("B_ID"));
		
		//	FL_ID
		dbObjParams.clear();
		dbObjParams.put("B_ID", B_ID);
		String FL_ID = ObjectUtils.toString(analysisRequestService.selectJunsuFLID(dbObjParams));
		dbObjParams.put("FL_ID", FL_ID);
		
		ArrayList<HashMap<String, Object>> showFileList = analysisRequestService.selectJunsuShowFileList(dbObjParams);
		String jArr = JSONArray.toJSONString(showFileList) ;
		
		JSONObject jObj = new JSONObject();
		jObj.put("result", jArr);
		return jObj;
	}

	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/requestAnalysisFileUpload", method=RequestMethod.POST)
	public JSONObject RequestAnalysisFileUpload(MultipartHttpServletRequest req) throws IOException {

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		try
		{
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

			String PROJECT_NAME = ObjectUtils.toString(req.getParameter("projectId"));
			dbObjParams.put("PROJECT_NAME", PROJECT_NAME);
			String PROJECT_ID = ObjectUtils.toString(analysisRequestService.selectProjectID(dbObjParams)).trim();
			//	빌드 아이디
			String B_BUILDID = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("finalFortifyID")));
			//	빌드 제목
			String B_TITLE = ObjectUtils.toString(req.getParameter("finalFortifyTitle"));
			//	빌드 타입(0:일반, 1:전수, 2:긴급)
			String B_BUILDTYPE = returnBUILDTYPE(CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("finalFortifyType"))));
			//  재분석 여부
			String REQUESTNEW = ObjectUtils.toString(req.getParameter("requestNew"));
			//  C프로그램
			String C_PROGRAM = ObjectUtils.toString(req.getParameter("cProgram"));
			//  C업무그룹명
			String C_TASK = ObjectUtils.toString(req.getParameter("cTask"));
			//	U_ID
			HttpSession session = req.getSession();
			String U_ID = ObjectUtils.toString(session.getAttribute("UID")).trim();

			// 업로드 파일명 선언
			String FileName = "";

			dbObjParams.clear();
			dbObjParams.put("B_BUILDID", B_BUILDID);
			dbObjParams.put("B_TITLE", B_TITLE);
			dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
			dbObjParams.put("U_ID", U_ID);
			dbObjParams.put("PROJECT_ID", PROJECT_ID);
			analysisRequestService.insertBuildID(dbObjParams);

			dbObjParams.clear();

			B_BUILDID = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("finalFortifyID")));
			B_BUILDTYPE = returnBUILDTYPE(CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("finalFortifyType"))));

			CompressionUtil cu = new CompressionUtil();
			MultipartFile uploadFile = req.getFile("finalFortifyFile");
			if (C_PROGRAM.equals("99")) {		// 하나은행 특정C프로그램(SM, BM, BATCH) 이 아닐경우 zip 파일 영문처리
				FileName = cu.convertZipFileName(CommonUtils.filterFilePath(uploadFile.getOriginalFilename()));
			} else {		// 하나은행 특정C프로그램(SM, BM, BATCH) 일경우 txt 파일 영문처리
				FileName = cu.convertTxtFileName(CommonUtils.filterFilePath(uploadFile.getOriginalFilename()));
			}

			File New_WORKDIR = returnWorkPath(MANAGEMENT_WEBBASEDIR, B_BUILDID,U_ID);
			boolean resultMkdirs = New_WORKDIR.mkdirs();
			if(resultMkdirs){
				File saveFile = new File(New_WORKDIR, FileName);

				try {
					uploadFile.transferTo(saveFile);
				} catch (IllegalStateException e) {
					logger.error(e.getMessage());
					return null;
				} catch (IOException e) {
					logger.error(e.getMessage());
					return null;
				}

				JSONObject msgJObj = new JSONObject();
				if(saveFile.exists()){
					File destDir = new File(saveFile.getParent());
					int idx = saveFile.getName().lastIndexOf(".");
					String diffDir = saveFile.getParent().toString() + "/" + saveFile.getName().substring(0, idx);
					File txtDestDir = new File(diffDir);
					ArrayList<String> cHanaFileLNameList = null;
					String[] unzipDestDirs = null;
					File unzipDestHomeDir = null;
					if (C_PROGRAM.equals("99")) {		// 업로드파일 unzip 후 경로 저장
						unzipDestDirs = cu.unzip(saveFile, destDir, "EUC-KR");
						unzipDestHomeDir = new File(ObjectUtils.toString(unzipDestDirs[1]).trim());
					} else {		// 하나은행 특정C프로그램(SM, BM, BATCH) 일 경우 임시파일 생성 후 디렉토리 지정
						cHanaFileLNameList = CommonUtils.cHanaFileLNameList(saveFile);	// 파일리스트 확인필요(임시로그)
						cu.cHanaTmpFileMake(txtDestDir,cHanaFileLNameList);	// 파일생성 확인필요(임시로그)
						unzipDestHomeDir = new File(ObjectUtils.toString(txtDestDir).trim());
					}

					ArrayList<File> fileList = new ArrayList<File>();
					cu.findSubFiles(unzipDestHomeDir, fileList);
					String BUILD_TYPE = CommonUtils.getIsJava(fileList);
					File zipFileName = new File(diffDir + ".zip");

					if (C_PROGRAM.equals("99")) {
						cu.zip(fileList, saveFile, "UTF-8");
					} else {
						cu.zip(fileList, zipFileName, "UTF-8");
					}
					logger.info("=========== BUILD_TYPE : " + BUILD_TYPE);

					if(BUILD_TYPE.equals("99")) {

						msgJObj.put("msg", "buildTypeError");
						cu.deleteSubFiles(New_WORKDIR);
						return msgJObj;
					}

					dbObjParams.clear();
					dbObjParams.put("B_BUILDID", B_BUILDID);
					HashMap<String, Object> resultMap = analysisRequestService.selectBID(dbObjParams);
					String B_ID = ObjectUtils.toString(resultMap.get("B_ID")).trim();
					PROJECT_ID = ObjectUtils.toString(resultMap.get("PROJECT_ID")).trim();
					final HashMap<String, Object> params = new HashMap<String, Object>();
					params.put("U_ID", U_ID);
					params.put("B_ID", B_ID);
					params.put("B_BUILDID", B_BUILDID);
					params.put("B_BUILDTYPE", B_BUILDTYPE);
					if (C_PROGRAM.equals("99")) {
						params.put("FL_FPATH", ObjectUtils.toString(saveFile).trim());
					} else {
						params.put("FL_FPATH", ObjectUtils.toString(zipFileName).trim());
					}
					//	-- 분석유형 (0:WEB, 1: Eclipse Plug-In, 2: Android Plug-In)
					params.put("FL_ANALYSISTYPE", "0");
					params.put("PROJECT_ID", PROJECT_ID);
					params.put("C_TASK", C_TASK);
					params.put("C_PROGRAM", C_PROGRAM);
					params.put("SB_ID",accountService.getUserIdByUId(U_ID));
					String FL_ID = null;
					//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
					if(B_BUILDTYPE.equals("1")){
						//	00: 전수 분석 요청 중, insertJunsuFPRListAnalysisRequest DB 입력
						HashMap<String, Object> result = analysisRequestService.insertJunsuFPRListAnalysisRequest(params);
						FL_ID = ObjectUtils.toString(result.get("J_FL_ID")).trim();
						params.put("FL_ID", FL_ID);
					} else {
						//	00: 분석 요청 중, insertFPRListAnalysisRequest DB 입력
						HashMap<String, Object> result = analysisRequestService.insertFPRListAnalysisRequest(params);
						FL_ID = ObjectUtils.toString(result.get("FL_ID")).trim();
						params.put("FL_ID", FL_ID);
					}
					final AnalysisWorkQueue workQueue = AnalysisWorkQueue.getInstance();
					new Thread(new Runnable() {
						@Override
						public void run() {
							workQueue.put(params);
						}
					}).start();


					msgJObj.put("msg", "success");
					return msgJObj;
				} else {
					msgJObj.put("msg", "err");
					return msgJObj;
				}
			}
			else{
				return null;
			}
		}
		catch (Exception ex)
		{
			logger.error(ex.getMessage());
		}

		return null;
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/Status/BuildRequest", method=RequestMethod.POST)
	public void updateFPRListBuildRequest(@RequestParam HashMap<String, Object> params){
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();

		// Build Server IP
		String B_ADDRESS = ObjectUtils.toString(params.get("B_ADDRESS")).trim();

		if( !StringUtils.isEmpty(FL_ID) && !StringUtils.isEmpty(B_BUILDTYPE)){
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("FL_ID", FL_ID);
			dbObjParams.put("B_ADDRESS", B_ADDRESS);

			//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
			if(B_BUILDTYPE.equals("1")){
				analysisRequestService.updateJunsuFPRListBuildRequest(dbObjParams);
			} else {
				analysisRequestService.updateFPRListBuildRequest(dbObjParams);
			}
			logger.info("updateFPRListBuildRequest");
		}
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/Status/Building", method=RequestMethod.POST)
	public void updateFPRListBuilding(@RequestParam HashMap<String, Object> params){
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if( !StringUtils.isEmpty(FL_ID) && !StringUtils.isEmpty(B_BUILDTYPE)){
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("FL_ID", FL_ID);
			//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
			if(B_BUILDTYPE.equals("1")){
				analysisRequestService.updateJunsuFPRListBuilding(dbObjParams);
			} else {
				analysisRequestService.updateFPRListBuilding(dbObjParams);
			}
			logger.info("updateFPRListBuilding");
		}		
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/Status/BuildFail", method=RequestMethod.POST)
	public void updateFPRListFailedAnalysisCompile(@RequestParam HashMap<String, Object> params){
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if( !StringUtils.isEmpty(FL_ID) && !StringUtils.isEmpty(B_BUILDTYPE)){
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("FL_ID", FL_ID);
			//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
			if(B_BUILDTYPE.equals("1")){
				analysisRequestService.updateJunsuFPRListFailedAnalysisCompile(dbObjParams);
			} else {
				analysisRequestService.updateFPRListFailedAnalysisCompile(dbObjParams);
			}
			logger.info("updateFPRListFailedAnalysisCompile");
		}		
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/Status/AnalysisRequest", method=RequestMethod.POST)
	public void updateFPRListAnalysisRequest(@RequestParam HashMap<String, Object> params){
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();

		// Analysis Server IP
		String A_ADDRESS = ObjectUtils.toString(params.get("A_ADDRESS")).trim();

		if( !StringUtils.isEmpty(FL_ID) && !StringUtils.isEmpty(B_BUILDTYPE)){
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("FL_ID", FL_ID);
			dbObjParams.put("A_ADDRESS", A_ADDRESS);

			//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
			if(B_BUILDTYPE.equals("1")){
				analysisRequestService.updateJunsuFPRListAnalysisRequest(dbObjParams);
			} else {
				analysisRequestService.updateFPRListAnalysisRequest(dbObjParams);
			}
			logger.info("updateFPRListAnalysisRequest");
		}
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/Status/Analyzing", method=RequestMethod.POST)
	public void updateFPRListAnalyzing(@RequestParam HashMap<String, Object> params){
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if( !StringUtils.isEmpty(FL_ID) && !StringUtils.isEmpty(B_BUILDTYPE)){
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("FL_ID", FL_ID);
			//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
			if(B_BUILDTYPE.equals("1")){
				analysisRequestService.updateJunsuFPRListAnalyzing(dbObjParams);
			} else {
				analysisRequestService.updateFPRListAnalyzing(dbObjParams);
			}
			logger.info("updateFPRListAnalyzing");
		}
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/Status/AnalysisFail", method=RequestMethod.POST)
	public void updateFPRListFailedAnalysis(@RequestParam HashMap<String, Object> params){
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if( !StringUtils.isEmpty(FL_ID) && !StringUtils.isEmpty(B_BUILDTYPE)){
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("FL_ID", FL_ID);
			//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
			if(B_BUILDTYPE.equals("1")){
				analysisRequestService.updateJunsuFPRListFailedAnalysis(dbObjParams);
			} else {
				analysisRequestService.updateFPRListFailedAnalysis(dbObjParams);
			}
			logger.info("updateFPRListFailedAnalysis");
		}
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/createJunsuFortifyID", method=RequestMethod.POST)
	public JSONObject createJunsuFortifyID(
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

	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/requestJunsuAnalysisFileUpload", method=RequestMethod.POST)
	public JSONObject requestJunsuAnalysisFileUpload(MultipartHttpServletRequest req) {


		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		String B_BUILDID = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("finalFortifyID")));
		String B_BUILDTYPE = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("finalFortifyType")));
		String ID = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("ID")));
		//  C프로그램
		String C_PROGRAM = ObjectUtils.toString(req.getParameter("cProgram"));
		//  C업무그룹명
		String C_TASK = ObjectUtils.toString(req.getParameter("cTask"));
		// 업로드 파일명 선언
		String FileName = "";

//		logger.info("B_BUILDID : " + B_BUILDID);
//		logger.info("B_BUILDTYPE : " + B_BUILDTYPE);
//		logger.info("ID : " + ID);

		dbObjParams.clear();
		dbObjParams.put("B_BUILDID", B_BUILDID);
		String UID = ObjectUtils.toString(analysisRequestService.selectBUILDToUserID(dbObjParams)).trim();

		CompressionUtil cu = new CompressionUtil();
		MultipartFile uploadFile = req.getFile("finalFortifyFile");

		if (C_PROGRAM.equals("99")) {		// C프로그램이 아닐경우 zip 파일 영문처리
			FileName = cu.convertZipFileName(CommonUtils.filterFilePath(uploadFile.getOriginalFilename()));
		} else {		// C프로그램일경우 txt 파일 영문처리
			FileName = cu.convertTxtFileName(CommonUtils.filterFilePath(uploadFile.getOriginalFilename()));
		}


		File New_WORKDIR = returnWorkPath(MANAGEMENT_WEBBASEDIR, B_BUILDID,UID);
		boolean resultMkdirs = New_WORKDIR.mkdirs();
		if (resultMkdirs) {
			File saveFile = new File(New_WORKDIR, FileName);
			try {
				uploadFile.transferTo(saveFile);
			} catch (IllegalStateException e) {
				logger.error(e.getMessage());
				return null;
			} catch (IOException e) {
				logger.error(e.getMessage());
				return null;
			}

			if (saveFile.exists()) {
				dbObjParams.clear();
				dbObjParams.put("B_BUILDID", B_BUILDID);
				HashMap<String, Object> resultMap = analysisRequestService.selectBID(dbObjParams);
				String BID = ObjectUtils.toString(resultMap.get("B_ID")).trim();
				String PROJECT_ID = ObjectUtils.toString(resultMap.get("PROJECT_ID")).trim();

				String FL_FPATH = ObjectUtils.toString(saveFile).trim();
				String FL_ANALYSISTYPE = "5";

				final HashMap<String, Object> params = new HashMap<String, Object>();
				params.put("U_ID", UID);
				params.put("B_ID", BID);
				params.put("B_BUILDID", B_BUILDID);
				params.put("B_BUILDTYPE", B_BUILDTYPE);
				params.put("FL_FPATH", FL_FPATH);
				//	-- 분석유형 (0:WEB, 1: Eclipse Plug-In, 2: Android Plug-In , 3: C , 4 : XCode , 5 : Batch)
				params.put("FL_ANALYSISTYPE", FL_ANALYSISTYPE);
				params.put("PROJECT_ID", PROJECT_ID);
				params.put("C_TASK", C_TASK);
				params.put("C_PROGRAM", C_PROGRAM);

				String FL_ID = null;
				//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
				if (B_BUILDTYPE.equals("1")) {
					//	00: 전수 분석 요청 중, insertJunsuFPRListAnalysisRequest DB 입력
					HashMap<String, Object> result = analysisRequestService.insertJunsuFPRListAnalysisRequest(params);
					FL_ID = ObjectUtils.toString(result.get("J_FL_ID")).trim();
					params.put("FL_ID", FL_ID);
				} else {
					//	00: 분석 요청 중, insertFPRListAnalysisRequest DB 입력
					HashMap<String, Object> result = analysisRequestService.insertFPRListAnalysisRequest(params);
					FL_ID = ObjectUtils.toString(result.get("FL_ID")).trim();
					params.put("FL_ID", FL_ID);
				}

//					final AnalysisWorkQueue workQueue = AnalysisWorkQueue.getInstance();
//					new Thread(new Runnable() {
//						@Override
//						public void run() {
//							workQueue.put(params);
//						}
//					}).start();


				logger.debug("Before Run Process");

				final AnalysisWorkQueue workQueue = AnalysisWorkQueue.getInstance();
				new Thread(new Runnable() {
					@Override
					public void run() {
						workQueue.put(params);
					}
				}).start();

//				RunProcessSCA runSCA = new RunProcessSCA();
//				runSCA.JunsuAnalysisSCA(B_BUILDTYPE, FL_FPATH, FL_ANALYSISTYPE, UID, BID, B_BUILDID, FL_ID, PROJECT_ID, C_PROGRAM, C_TASK);

				logger.debug("After Run Process");

				JSONObject msgJObj = new JSONObject();
				msgJObj.put("msg", "success");
				return msgJObj;
			} else {
				JSONObject msgJObj = new JSONObject();
				msgJObj.put("msg", "err");
				return msgJObj;
			}
		} else {
			JSONObject msgJObj = new JSONObject();
			msgJObj.put("msg", "err : make dir");
			return msgJObj;
		}


	}


	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/deleteFortifyID", method=RequestMethod.POST)
	public JSONObject deleteFortifyID( HttpServletRequest req, @RequestParam(value="BID[]") String[] arrBID, @RequestParam(value="BUILDTYPE[]") char[] arrBUILDTYPE){
		try
		{
			for(int i = 0 ; i < arrBID.length ; i++)
			{
				String BID = arrBID[i];

				//logger.info(BID);

				if (arrBUILDTYPE[i] == '0') {
					analysisRequestService.deleteFortifyID(BID);
				} else if (arrBUILDTYPE[i] == '1') {
					analysisRequestService.deleteJunsuFortifyID(BID);
				}
			}
		}
		catch (Exception ex)
		{
			logger.error((ex.toString()));
		}





		JSONObject jObj = new JSONObject();
		jObj.put("result", "success");
		return jObj;

	}

	@RequestMapping(value="/apiExcelDownload/{path}/{fileName}")
	public void apiExcelDownload(HttpServletRequest req, HttpServletResponse res, @PathVariable("path") String rootPath, @PathVariable("fileName") String fileName){

		try
		{
			String localPath = MANAGEMENT_PLUGINBASEDIR + "/" + rootPath;

			fileName = fileName + ".xlsx";

			File fileExcel = new File(localPath , fileName);

			logger.info("localPath:" + localPath);
			logger.info("fileName:" + fileName);
			logger.info("localPath:" + fileExcel.exists());

			if(fileExcel.exists())
			{
				res.setHeader("Content-Disposition", "attachment;filename=\""+ fileExcel.getName() +"\";");
				res.setHeader("Content-Transfer-Encoding", "binary");

				OutputStream out = null;
				FileInputStream fis = null;
				try {
					out = res.getOutputStream();
					fis = new FileInputStream(fileExcel);
					FileCopyUtils.copy(fis, out);
					out.flush();
				} catch (IOException e) {
					logger.info(e.getMessage());
				} finally {
					if(fis!=null){ try { fis.close(); } catch (IOException e) { logger.error(e.getMessage()); }}
					if(out!=null){ try { out.close(); } catch (IOException e) { logger.error(e.getMessage()); }}
				}
			}
		}
		catch (Exception ex)
		{
			logger.error(ex.toString());
		}


	}

	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/getleaderRole", method=RequestMethod.POST)
	public JSONObject getleaderRole(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		params.put("uId",UID);


		ArrayList<HashMap<String, Object>> roleList = analysisRequestService.selectProjectReaderRole(params);

		JSONObject jObj = new JSONObject();

		if( roleList.size() > 0 )
		{
			jObj.put("role", "leader");
		}
		else
		{
			jObj.put("role", "user");
		}

		return jObj;
	}


	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/getProjectList",method = RequestMethod.POST)
	public JSONObject getProjectList(HttpServletRequest req){
		//0.리턴 객체 생성
		JSONObject jObj = new JSONObject();

		//1.로그인 정합성 체크
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			jObj.put("msg","로그인세션이 만료되었거나, 비정상적 로그인상태입니다.");
			return jObj;
		}

		//2.U_ID불러오기
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

		//3.HashMap 리스트 생성
		ArrayList<HashMap<String, Object>> projectListRequest = new ArrayList<HashMap<String, Object>>();

		//4.사용자권한별 프로젝트 리스트 가져오기
		switch (userLevel) {
			// 사용자
			case "0":
				projectListRequest = analysisRequestService.selectProjectListByUIdRequest(UID);
				break;
			// 관리자
			case "1":
				projectListRequest = analysisRequestService.selectProjectListRequest();
				break;
			// 팀관리자
			case "2":
				projectListRequest = analysisRequestService.selectProjectListByUIdRequest(UID);
				break;
		}

		//5.프로젝트리스트가 없을경우 msg put
		if(projectListRequest.size() == 0){
			jObj.put("msg","분석가능한 프로젝트가 존재하지않습니다.");
			return jObj;
		}

		//6.프로젝트 리스트 객체에 put
		jObj.put("projectListRequest",projectListRequest);

		//7.리턴
		return jObj;
	}


	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/requestPipeLineAnalysisFileUpload", method=RequestMethod.POST)
	public JSONObject requestPipeLineAnalysisFileUpload(MultipartHttpServletRequest req) {


		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		String B_BUILDID = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("finalFortifyID")));
		String B_BUILDTYPE = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("finalFortifyType")));
		String ID = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("ID")));
		//  C프로그램
		String C_PROGRAM = ObjectUtils.toString(req.getParameter("cProgram"));
		//  C업무그룹명
		String C_TASK = ObjectUtils.toString(req.getParameter("cTask"));
		// 업로드 파일명 선언
		String FileName = "";

		logger.info("B_BUILDID : " + B_BUILDID);
		logger.info("B_BUILDTYPE : " + B_BUILDTYPE);
		logger.info("ID : " + ID);

		dbObjParams.clear();
		dbObjParams.put("B_BUILDID", B_BUILDID);
		String UID = ObjectUtils.toString(analysisRequestService.selectBUILDToUserID(dbObjParams)).trim();

		CompressionUtil cu = new CompressionUtil();
		MultipartFile uploadFile = req.getFile("finalFortifyFile");

		if (C_PROGRAM.equals("99")) {		// C프로그램이 아닐경우 zip 파일 영문처리
			FileName = cu.convertZipFileName(CommonUtils.filterFilePath(uploadFile.getOriginalFilename()));
		} else {		// C프로그램일경우 txt 파일 영문처리
			FileName = cu.convertTxtFileName(CommonUtils.filterFilePath(uploadFile.getOriginalFilename()));
		}


		File New_WORKDIR = returnWorkPath(MANAGEMENT_WEBBASEDIR, B_BUILDID,UID);
		boolean resultMkdirs = New_WORKDIR.mkdirs();
		if (resultMkdirs) {
			File saveFile = new File(New_WORKDIR, FileName);
			try {
				uploadFile.transferTo(saveFile);
			} catch (IllegalStateException e) {
				logger.error(e.getMessage());
				return null;
			} catch (IOException e) {
				logger.error(e.getMessage());
				return null;
			}

			if (saveFile.exists()) {
				dbObjParams.clear();
				dbObjParams.put("B_BUILDID", B_BUILDID);
				HashMap<String, Object> resultMap = analysisRequestService.selectBID(dbObjParams);
				String BID = ObjectUtils.toString(resultMap.get("B_ID")).trim();
				String PROJECT_ID = ObjectUtils.toString(resultMap.get("PROJECT_ID")).trim();

				String FL_FPATH = ObjectUtils.toString(saveFile).trim();
				String FL_ANALYSISTYPE = "6"; // 6 : CI/CD

				final HashMap<String, Object> params = new HashMap<String, Object>();
				params.put("U_ID", UID);
				params.put("B_ID", BID);
				params.put("B_BUILDID", B_BUILDID);
				params.put("B_BUILDTYPE", B_BUILDTYPE);
				params.put("FL_FPATH", FL_FPATH);
				//	-- 분석유형 (0:WEB, 1: Eclipse Plug-In, 2: Android Plug-In , 3: C , 4 : XCode , 5 : Batch)
				params.put("FL_ANALYSISTYPE", FL_ANALYSISTYPE);
				params.put("PROJECT_ID", PROJECT_ID);
				params.put("C_TASK", C_TASK);
				params.put("C_PROGRAM", C_PROGRAM);
				params.put("SB_ID",ID);

				String FL_ID = null;
				//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
				if (B_BUILDTYPE.equals("1")) {
					//	00: 전수 분석 요청 중, insertJunsuFPRListAnalysisRequest DB 입력
					HashMap<String, Object> result = analysisRequestService.insertJunsuFPRListAnalysisRequest(params);
					FL_ID = ObjectUtils.toString(result.get("J_FL_ID")).trim();
					params.put("FL_ID", FL_ID);
				} else {
					//	00: 분석 요청 중, insertFPRListAnalysisRequest DB 입력
					HashMap<String, Object> result = analysisRequestService.insertFPRListAnalysisRequest(params);
					FL_ID = ObjectUtils.toString(result.get("FL_ID")).trim();
					params.put("FL_ID", FL_ID);
				}

				logger.debug("Before Run Process");

//				RunProcessSCA runSCA = new RunProcessSCA();
//				runSCA.AnalysisSCA(B_BUILDTYPE, FL_FPATH, FL_ANALYSISTYPE, UID, BID, B_BUILDID, FL_ID, PROJECT_ID,"", C_PROGRAM, C_TASK);

				final AnalysisWorkQueue workQueue = AnalysisWorkQueue.getInstance();
				new Thread(new Runnable() {
					@Override
					public void run() {
						workQueue.put(params);
					}
				}).start();

				logger.debug("After Run Process");

				JSONObject msgJObj = new JSONObject();
				msgJObj.put("msg", "success");
				return msgJObj;
			} else {
				JSONObject msgJObj = new JSONObject();
				msgJObj.put("msg", "err");
				return msgJObj;
			}
		} else {
			JSONObject msgJObj = new JSONObject();
			msgJObj.put("msg", "err : make dir");
			return msgJObj;
		}


	}

	//파일 디렉토리 동기화
	@ResponseBody
	@RequestMapping(value="/AnalysisRequest/SyncDirectory", method=RequestMethod.POST)
	public JSONObject SyncDirectory(@RequestParam("fileSyncArr") MultipartFile[] fileSyncArr,@RequestParam("saveDir") String saveDir) {
		JSONObject response = new JSONObject();

		// 폴더 생성 로직 추가
		File directory = new File(saveDir);
		if (!directory.exists()) {
			if (directory.mkdirs()) {
				logger.debug("Directory created: " + directory.getAbsolutePath());
			} else {
				logger.debug("Failed to create directory: " + directory.getAbsolutePath());
				response.put("error", "Failed to create directory");
				return response;
			}
		}

		// 파일 저장 로직 수행
		for (MultipartFile multipartFile : fileSyncArr) {
			try {
				// MultipartFile에서 파일명 가져오기
				String fileName = ObjectUtils.toString(multipartFile.getOriginalFilename()).trim();

				// 파일을 실제 경로에 저장
				File fileToSave = new File(saveDir, fileName);
				multipartFile.transferTo(fileToSave);

				// 파일 저장 성공 메시지 출력
				logger.debug("File saved: " + fileToSave.getAbsolutePath());
			} catch (IOException e) {
				// 파일 저장 실패 메시지 출력
				logger.debug("Failed to save file: " + e.getMessage());
				response.put("error", "Failed to save file");
				return response;
			}
		}

		response.put("success", "Files saved successfully");
		return response;
	}

}
