package kr.co.tobenix.secureboard.web;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import kr.co.tobenix.secureboard.service.AnalysisRequestService;
import kr.co.tobenix.secureboard.service.DeptResultsService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.apache.tools.ant.taskdefs.condition.Http;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.text.SimpleDateFormat;
import java.util.*;

@Controller
public class DeptResultsController {

    private final static Logger logger = Logger.getLogger(DeptResultsController.class);

    @Resource(name="deptResultsService")
    private DeptResultsService deptResultsService;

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

    @RequestMapping(value="/DeptResults")
    public String DeptResults(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
    {

        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }

        HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

        //	분석결과 검색
        int currentPageNo = 1;
        if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
            currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
        }

        int defaultPageRows = 50;
        if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("defaultPageRows")).trim())){
            defaultPageRows = Integer.parseInt(ObjectUtils.toString(params.get("defaultPageRows")).trim());
        }

        //logger.info("defaultPageRows : " + defaultPageRows);

//        PaginationInfo paginationInfo = new PaginationInfo();
//        paginationInfo.setCurrentPageNo(currentPageNo);
//        paginationInfo.setRecordCountPerPage(defaultPageRows);
//        paginationInfo.setPageSize(5);

        dbObjParams.clear();


        //	U_ID
        HttpSession session = req.getSession();
        String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
        String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
        String userTeam = ObjectUtils.toString(session.getAttribute("userTeam")).trim();


        //	searchTeamName
        String searchTeamName = ObjectUtils.toString(params.get("searchTeamName")).trim();
        if( !StringUtils.isEmpty(searchTeamName)){
            dbObjParams.put("searchTeamName", searchTeamName);
            model.addAttribute("searchTeamName", searchTeamName);
        }

        // 팀 관리자 이면 부서를 넣어 준다.
        if( "2".equals(userLevel))
        {
            dbObjParams.put("searchTeamName", userTeam);
        }

        //	searchUserID
        String searchUserID = ObjectUtils.toString(params.get("searchUserID")).trim();
        if( !StringUtils.isEmpty(searchUserID)){
            dbObjParams.put("searchUserID", searchUserID);
            model.addAttribute("searchUserID", searchUserID);
        }

        //	searchUserName
        String searchUserName = ObjectUtils.toString(params.get("searchUserName")).trim();
        if( !StringUtils.isEmpty(searchUserName)){
            dbObjParams.put("searchUserName", searchUserName);
            model.addAttribute("searchUserName", searchUserName);
        }

        //	searchUserAuth
        String searchUserAuth = ObjectUtils.toString(params.get("searchUserAuth")).trim();
        if( !StringUtils.isEmpty(searchUserAuth)){

            if( !"-".equals(searchUserAuth))
            {
                dbObjParams.put("searchUserAuth", searchUserAuth);
                model.addAttribute("searchUserAuth", searchUserAuth);
            }

        }

        //	검색 날짜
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


        ArrayList<HashMap<String, Object>> deptResultsList = deptResultsService.selectDeptResultsList(dbObjParams);

        model.addAttribute("deptResultsList", deptResultsList);

        String page = CommonUtils.getPage(req, "DeptResults");
        return page;
    }


    @ResponseBody
    @RequestMapping(value="/DeptResults/AnalysisResults", method= RequestMethod.POST)
    public JSONObject AnalysisResults(
            HttpServletRequest req
            , @RequestParam HashMap<String, Object> params){


        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){ return null; }


        HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

        String U_ID = ObjectUtils.toString(params.get("U_ID")).trim();
        if(StringUtils.isEmpty(U_ID)){ return null; }

        String sdate = ObjectUtils.toString(params.get("sdate")).trim();
        if(StringUtils.isEmpty(sdate)){ return null; }

        String edate = ObjectUtils.toString(params.get("edate")).trim();
        if(StringUtils.isEmpty(edate)){ return null; }


        ArrayList<HashMap<String, Object>> HistoryList = null;

        HistoryList = deptResultsService.selectFprList(params);

        String jArr = JSONArray.toJSONString(HistoryList) ;


        JSONObject jObj = new JSONObject();
        jObj.put("result", jArr);

        return jObj;

    }

    @ResponseBody
    @RequestMapping(value="/DeptResults/SupressResults", method= RequestMethod.POST)
    public JSONObject SupressResults(
            HttpServletRequest req
            , @RequestParam HashMap<String, Object> params){


        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){ return null; }


        HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

        String U_ID = ObjectUtils.toString(params.get("U_ID")).trim();
        if(StringUtils.isEmpty(U_ID)){ return null; }

        String sdate = ObjectUtils.toString(params.get("sdate")).trim();
        if(StringUtils.isEmpty(sdate)){ return null; }

        String edate = ObjectUtils.toString(params.get("edate")).trim();
        if(StringUtils.isEmpty(edate)){ return null; }


        ArrayList<HashMap<String, Object>> HistoryList = null;

        HistoryList = deptResultsService.selectSupressDetail(params);

        String jArr = JSONArray.toJSONString(HistoryList) ;


        JSONObject jObj = new JSONObject();
        jObj.put("result", jArr);

        return jObj;

    }

    @ResponseBody
    @RequestMapping(value="/DeptResults/searchDeptResult")
    public JSONObject searchDeptResult(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        // 사용자 검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){
            return null;
        }

        // 리턴 객체 생성
        JSONObject jObj = new JSONObject();

        // DB접근 객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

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

        // 일반검사 통계(유저) 조회

        HttpSession session = req.getSession();
        String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
        String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
        String userTeam = ObjectUtils.toString(session.getAttribute("userTeam")).trim();

        String searchTeamName = ObjectUtils.toString(params.get("searchTeamName")).trim();
        if( !StringUtils.isEmpty(searchTeamName)){
            dbObjParams.put("searchTeamName", searchTeamName);
        }

        if( "2".equals(userLevel))
        {
            dbObjParams.put("searchTeamName", userTeam);
        }

        String searchUserID = ObjectUtils.toString(params.get("searchUserID")).trim();
        if( !StringUtils.isEmpty(searchUserID)){
            dbObjParams.put("searchUserID", searchUserID);
        }

        String searchUserName = ObjectUtils.toString(params.get("searchUserName")).trim();
        if( !StringUtils.isEmpty(searchUserName)){
            dbObjParams.put("searchUserName", searchUserName);
        }

        String searchUserAuth = ObjectUtils.toString(params.get("searchUserAuth")).trim();
        if( !StringUtils.isEmpty(searchUserAuth)){
            if( !"-".equals(searchUserAuth))
            {
                dbObjParams.put("searchUserAuth", searchUserAuth);
            }
        }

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

        int totCnt = deptResultsService.selectDeptResultsCnt(dbObjParams);
        ArrayList<HashMap<String, Object>> deptResultsList = deptResultsService.selectDeptResultsList(dbObjParams);

        jObj.put("draw",draw);
        jObj.put("recordsTotal", totCnt);
        jObj.put("recordsFiltered", totCnt);
        jObj.put("data",deptResultsList);

        return jObj;


    }

}
