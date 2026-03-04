package kr.co.tobenix.secureboard.web;

import kr.co.tobenix.secureboard.service.LogBoardService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;

@Controller
public class LogBoardController {

    private final static Logger logger = Logger.getLogger(LogBoardController.class);

    @Autowired
    private LogBoardService logBoardService;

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

    @RequestMapping(value = "/LogBoard")
    public String logBoard(HttpServletRequest req){


        return "admin/logBoard";
    }

    @ResponseBody
    @RequestMapping(value="/logBoard/loginLogs",method = RequestMethod.POST)
    public JSONObject getLoginLogs(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        // 사용자검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){
            return null;
        }

        // DB접근 객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

        // searchFilter

        String searchName = ObjectUtils.toString(params.get("searchName")).trim();
        if( !StringUtils.isEmpty(searchName)){
            dbObjParams.put("searchName",searchName);
        }

        String searchTarget = ObjectUtils.toString(params.get("searchTarget")).trim();
        if( !StringUtils.isEmpty(searchTarget)){
            dbObjParams.put("searchTarget",searchTarget);
        }

        String searchContent = ObjectUtils.toString(params.get("searchContent")).trim();
        if( !StringUtils.isEmpty(searchContent)){

            if(searchContent.isEmpty()){ // 비어있을경우 전체검색

            }else if(searchContent.equals("login")){
                dbObjParams.put("searchContent","로그인 성공");
            }else if(searchContent.equals("loginfail")){
                dbObjParams.put("searchContent","로그인 실패");
            }else{
                JSONObject jObj = new JSONObject();

                jObj.put("draw",1);
                jObj.put("recordsTotal", 0);
                jObj.put("recordsFiltered", 0);
                jObj.put("data",new ArrayList<>());

                return jObj;
            }
        }

        // 분석 날짜
        String sdate = ObjectUtils.toString(params.get("sdate")).trim();
        String edate = ObjectUtils.toString(params.get("edate")).trim();
        if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
            dbObjParams.put("sdate", sdate + " 00:00:00");
            dbObjParams.put("edate", edate + " 23:59:59");
        } else {
            Date d = new Date();
            dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
            dbObjParams.put("edate", getNowTimeStamp(d));
        }

        // 페이징처리 start
        int indexStart = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
            indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
            indexStart++;
        }
        dbObjParams.put("firstIndex",indexStart);

        int indexEnd = 10;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
            indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
            indexEnd = indexStart + ( indexEnd - 1 );
        }
        dbObjParams.put("lastIndex",indexEnd);

        int draw = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
            draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
        }

        int totCnt = 0;
        ArrayList<HashMap<String, Object>> selectLoginLogs = new ArrayList<>();
        totCnt = logBoardService.getLoginLogTotCnt(dbObjParams);
        selectLoginLogs = logBoardService.getLoginLog(dbObjParams);


        // 리턴 객체 생성
        JSONObject jObj = new JSONObject();

        jObj.put("draw",draw);
        jObj.put("recordsTotal", totCnt);
        jObj.put("recordsFiltered", totCnt);
        jObj.put("data",selectLoginLogs);

        return jObj;
    }




    @ResponseBody
    @RequestMapping(value="/logBoard/projectLogs",method = RequestMethod.POST)
    public JSONObject getProjectLogs(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        // 사용자검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){
            return null;
        }

        // DB접근 객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

        // searchFilter

        String searchName = ObjectUtils.toString(params.get("searchName")).trim();
        if( !StringUtils.isEmpty(searchName)){
            dbObjParams.put("searchName",searchName);
        }

        String searchTarget = ObjectUtils.toString(params.get("searchTarget")).trim();
        if( !StringUtils.isEmpty(searchTarget)){
            dbObjParams.put("searchTarget",searchTarget);
        }

        String searchContent = ObjectUtils.toString(params.get("searchContent")).trim();
        if( !StringUtils.isEmpty(searchContent)){

            if(searchContent.isEmpty()){ // 비어있을경우 전체검색

            }else if(searchContent.equals("createproject")){
                dbObjParams.put("searchContent","프로젝트 생성");
            }else if(searchContent.equals("modifyproject")){
                dbObjParams.put("searchContent","프로젝트 정보 변경");
            }else if(searchContent.equals("deleteproject")){
                dbObjParams.put("searchContent","프로젝트 삭제");
            }else{
                JSONObject jObj = new JSONObject();

                jObj.put("draw",1);
                jObj.put("recordsTotal", 0);
                jObj.put("recordsFiltered", 0);
                jObj.put("data",new ArrayList<>());

                return jObj;
            }
        }

        // 분석 날짜
        String sdate = ObjectUtils.toString(params.get("sdate")).trim();
        String edate = ObjectUtils.toString(params.get("edate")).trim();
        if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
            dbObjParams.put("sdate", sdate + " 00:00:00");
            dbObjParams.put("edate", edate + " 23:59:59");
        } else {
            Date d = new Date();
            dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
            dbObjParams.put("edate", getNowTimeStamp(d));
        }

        // 페이징처리 start
        int indexStart = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
            indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
            indexStart++;
        }
        dbObjParams.put("firstIndex",indexStart);

        int indexEnd = 10;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
            indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
            indexEnd = indexStart + ( indexEnd - 1 );
        }
        dbObjParams.put("lastIndex",indexEnd);

        int draw = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
            draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
        }

        int totCnt = 0;
        ArrayList<HashMap<String, Object>> selectLoginLogs = new ArrayList<>();
        totCnt = logBoardService.getProjectLogTotCnt(dbObjParams);
        selectLoginLogs = logBoardService.getProjectLog(dbObjParams);


        // 리턴 객체 생성
        JSONObject jObj = new JSONObject();

        jObj.put("draw",draw);
        jObj.put("recordsTotal", totCnt);
        jObj.put("recordsFiltered", totCnt);
        jObj.put("data",selectLoginLogs);

        return jObj;
    }

    @ResponseBody
    @RequestMapping(value="/logBoard/userLogs",method = RequestMethod.POST)
    public JSONObject getUserLogs(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        // 사용자검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){
            return null;
        }

        // DB접근 객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

        // searchFilter

        String searchName = ObjectUtils.toString(params.get("searchName")).trim();
        if( !StringUtils.isEmpty(searchName)){
            dbObjParams.put("searchName",searchName);
        }

        String searchTarget = ObjectUtils.toString(params.get("searchTarget")).trim();
        if( !StringUtils.isEmpty(searchTarget)){
            dbObjParams.put("searchTarget",searchTarget);
        }

        String searchContent = ObjectUtils.toString(params.get("searchContent")).trim();
        if( !StringUtils.isEmpty(searchContent)){

            if(searchContent.isEmpty()){ // 비어있을경우 전체검색

            }else if(searchContent.equals("createuser")){
                dbObjParams.put("searchContent","사용자 등록");
            }else if(searchContent.equals("modifyuser")){
                dbObjParams.put("searchContent","사용자 정보 변경");
            }else if(searchContent.equals("resetuserpw")){
                dbObjParams.put("searchContent","사용자 비밀번호 초기화");
            }else if(searchContent.equals("activeuser")){
                dbObjParams.put("searchContent","사용자 활성화");
            }else if(searchContent.equals("deactiveuser")){
                dbObjParams.put("searchContent","사용자 비활성화");
            }else{
                JSONObject jObj = new JSONObject();

                jObj.put("draw",1);
                jObj.put("recordsTotal", 0);
                jObj.put("recordsFiltered", 0);
                jObj.put("data",new ArrayList<>());

                return jObj;
            }
        }

        // 분석 날짜
        String sdate = ObjectUtils.toString(params.get("sdate")).trim();
        String edate = ObjectUtils.toString(params.get("edate")).trim();
        if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
            dbObjParams.put("sdate", sdate + " 00:00:00");
            dbObjParams.put("edate", edate + " 23:59:59");
        } else {
            Date d = new Date();
            dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
            dbObjParams.put("edate", getNowTimeStamp(d));
        }

        // 페이징처리 start
        int indexStart = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
            indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
            indexStart++;
        }
        dbObjParams.put("firstIndex",indexStart);

        int indexEnd = 10;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
            indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
            indexEnd = indexStart + ( indexEnd - 1 );
        }
        dbObjParams.put("lastIndex",indexEnd);

        int draw = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
            draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
        }

        int totCnt = 0;
        ArrayList<HashMap<String, Object>> selectLoginLogs = new ArrayList<>();
        totCnt = logBoardService.getUserLogTotCnt(dbObjParams);
        selectLoginLogs = logBoardService.getUserLog(dbObjParams);


        // 리턴 객체 생성
        JSONObject jObj = new JSONObject();

        jObj.put("draw",draw);
        jObj.put("recordsTotal", totCnt);
        jObj.put("recordsFiltered", totCnt);
        jObj.put("data",selectLoginLogs);

        return jObj;
    }

    @ResponseBody
    @RequestMapping(value="/logBoard/pluginLogs",method = RequestMethod.POST)
    public JSONObject getPluginLogs(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        // 사용자검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){
            return null;
        }

        // DB접근 객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

        // searchFilter

        String searchName = ObjectUtils.toString(params.get("searchName")).trim();
        if( !StringUtils.isEmpty(searchName)){
            dbObjParams.put("searchName",searchName);
        }

        String searchTarget = ObjectUtils.toString(params.get("searchTarget")).trim();
        if( !StringUtils.isEmpty(searchTarget)){
            dbObjParams.put("searchTarget",searchTarget);
        }

        String searchContent = ObjectUtils.toString(params.get("searchContent")).trim();
        if( !StringUtils.isEmpty(searchContent)){

            if(searchContent.isEmpty()){ // 비어있을경우 전체검색

            }else if(searchContent.equals("login")){
                dbObjParams.put("searchContent","로그인 성공");
            }else if(searchContent.equals("loginfail")){
                dbObjParams.put("searchContent","로그인 실패");
            }else{
                JSONObject jObj = new JSONObject();

                jObj.put("draw",1);
                jObj.put("recordsTotal", 0);
                jObj.put("recordsFiltered", 0);
                jObj.put("data",new ArrayList<>());

                return jObj;
            }
        }

        // 분석 날짜
        String sdate = ObjectUtils.toString(params.get("sdate")).trim();
        String edate = ObjectUtils.toString(params.get("edate")).trim();
        if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
            dbObjParams.put("sdate", sdate + " 00:00:00");
            dbObjParams.put("edate", edate + " 23:59:59");
        } else {
            Date d = new Date();
            dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
            dbObjParams.put("edate", getNowTimeStamp(d));
        }

        // 페이징처리 start
        int indexStart = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
            indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
            indexStart++;
        }
        dbObjParams.put("firstIndex",indexStart);

        int indexEnd = 10;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
            indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
            indexEnd = indexStart + ( indexEnd - 1 );
        }
        dbObjParams.put("lastIndex",indexEnd);

        int draw = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
            draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
        }

        int totCnt = 0;
        ArrayList<HashMap<String, Object>> selectLoginLogs = new ArrayList<>();
        totCnt = logBoardService.getPluginLogTotCnt(dbObjParams);
        selectLoginLogs = logBoardService.getPluginLog(dbObjParams);


        // 리턴 객체 생성
        JSONObject jObj = new JSONObject();

        jObj.put("draw",draw);
        jObj.put("recordsTotal", totCnt);
        jObj.put("recordsFiltered", totCnt);
        jObj.put("data",selectLoginLogs);

        return jObj;

    }

    @ResponseBody
    @RequestMapping(value="/logBoard/tomcatLogs",method = RequestMethod.POST)
    public JSONObject getTomcatLogs(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        // 사용자검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){
            return null;
        }

        // DB접근 객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

        // searchFilter

        String searchName = ObjectUtils.toString(params.get("searchName")).trim();
        if( !StringUtils.isEmpty(searchName)){
            dbObjParams.put("searchName",searchName);
        }

        String searchTarget = ObjectUtils.toString(params.get("searchTarget")).trim();
        if( !StringUtils.isEmpty(searchTarget)){
            dbObjParams.put("searchTarget",searchTarget);
        }

        String searchContent = ObjectUtils.toString(params.get("searchContent")).trim();
        if( !StringUtils.isEmpty(searchContent)){

            if(searchContent.isEmpty()){ // 비어있을경우 전체검색

            }else if(searchContent.equals("activeTomcat")){
                dbObjParams.put("searchContent","재기동");
            }else if(searchContent.equals("destoryTomcat")){
                dbObjParams.put("searchContent","종료");
            }else{
                JSONObject jObj = new JSONObject();

                jObj.put("draw",1);
                jObj.put("recordsTotal", 0);
                jObj.put("recordsFiltered", 0);
                jObj.put("data",new ArrayList<>());

                return jObj;
            }
        }

        // 분석 날짜
        String sdate = ObjectUtils.toString(params.get("sdate")).trim();
        String edate = ObjectUtils.toString(params.get("edate")).trim();
        if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
            dbObjParams.put("sdate", sdate + " 00:00:00");
            dbObjParams.put("edate", edate + " 23:59:59");
        } else {
            Date d = new Date();
            dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
            dbObjParams.put("edate", getNowTimeStamp(d));
        }

        // 페이징처리 start
        int indexStart = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
            indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
            indexStart++;
        }
        dbObjParams.put("firstIndex",indexStart);

        int indexEnd = 10;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
            indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
            indexEnd = indexStart + ( indexEnd - 1 );
        }
        dbObjParams.put("lastIndex",indexEnd);

        int draw = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
            draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
        }

        int totCnt = 0;
        ArrayList<HashMap<String, Object>> selectLoginLogs = new ArrayList<>();
        totCnt = logBoardService.getTomcatLogTotCnt(dbObjParams);
        selectLoginLogs = logBoardService.getTomcatLog(dbObjParams);


        // 리턴 객체 생성
        JSONObject jObj = new JSONObject();

        jObj.put("draw",draw);
        jObj.put("recordsTotal", totCnt);
        jObj.put("recordsFiltered", totCnt);
        jObj.put("data",selectLoginLogs);

        return jObj;

    }

}
