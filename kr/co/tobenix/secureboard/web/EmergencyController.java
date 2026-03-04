package kr.co.tobenix.secureboard.web;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import kr.co.tobenix.secureboard.service.EmergencyService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

@Controller
public class EmergencyController {

    @Autowired
    private EmergencyService emergencyService;

    @RequestMapping(value = "/emergency")
    public String emergencyBoard(HttpServletRequest req,@RequestParam HashMap<String,Object> params,Model model){


        return "admin/emergency";
    }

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

    @ResponseBody
    @RequestMapping(value = "/emergency/changeIschecked",method = RequestMethod.POST)
    public JSONObject changeIschecked(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        if(!CommonUtils.isAuthorizedUser(req)){
            return null;
        }

        final String historyNo = ObjectUtils.toString(params.get("historyNo")).trim();
        final String status = ObjectUtils.toString(params.get("status")).trim();

        HashMap<String,Object> dbObjParams = new HashMap<>();
        dbObjParams.put("historyNo",historyNo);
        dbObjParams.put("status",status);

        try{
            emergencyService.changeIschecked(dbObjParams);
        }catch (Exception e){
            return null;
        }

        return new JSONObject();

    }

    @ResponseBody
    @RequestMapping(value = "/emergency/updateComment",method = RequestMethod.POST)
    public JSONObject updateComment(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        if(!CommonUtils.isAuthorizedUser(req)){
            return null;
        }

        final String historyNo = ObjectUtils.toString(params.get("historyNo")).trim();
        final String comment = ObjectUtils.toString(params.get("comment")).trim();

        HashMap<String,Object> dbObjParams = new HashMap<>();
        dbObjParams.put("historyNo",historyNo);
        dbObjParams.put("comment",comment);

        try{
            emergencyService.updateComment(dbObjParams);
        }catch (Exception e){
            return null;
        }

        return new JSONObject();

    }

    @ResponseBody
    @RequestMapping(value="/emergency/searchEmergencyList",method = RequestMethod.POST)
    public JSONObject searchEmergencyList(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

        // 사용자 검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){
            return null;
        }

        // 리턴 객체 생성
        JSONObject jObj = new JSONObject();

        // DB접근 객체 생성
        HashMap<String,Object> dbObjParams = new HashMap<>();

        // 페이징처리 Start
        int limit = 10;
        if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
            limit = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
        }
        dbObjParams.put("limit", limit);

        int draw = 1;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
            draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
        }

        int offset = 0;
        if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
            offset =  Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
        }
        dbObjParams.put("offset",offset);

        final String searchCsrNo = ObjectUtils.toString(params.get("searchCsrNo")).trim();
        final String searchName = ObjectUtils.toString(params.get("searchName")).trim();
        final String searchId = ObjectUtils.toString(params.get("searchId")).trim();
        final String searchRequestDiv = ObjectUtils.toString(params.get("searchRequestDiv")).trim();
        final String searchIsBypass = ObjectUtils.toString(params.get("searchIsBypass")).trim();
        final String sdate = ObjectUtils.toString(params.get("sdate")).trim();
        final String edate = ObjectUtils.toString(params.get("edate")).trim();

        if( !StringUtils.isEmpty(searchCsrNo)){
            dbObjParams.put("searchCsrNo",searchCsrNo);
        }
        if( !StringUtils.isEmpty(searchName)){
            dbObjParams.put("searchName",searchName);
        }
        if( !StringUtils.isEmpty(searchId)){
            dbObjParams.put("searchId",searchId);
        }
        if( !StringUtils.isEmpty(searchRequestDiv) && !"-".equals(searchRequestDiv)){
            dbObjParams.put("searchRequestDiv",searchRequestDiv);
        }
        if( !StringUtils.isEmpty(searchIsBypass) && !"-".equals(searchIsBypass)){
            dbObjParams.put("searchIsBypass",searchIsBypass);
        }
        if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
            dbObjParams.put("sdate", sdate + " 00:00:00");
            dbObjParams.put("edate", edate + " 23:59:59");
        } else {
            Date d = new Date();
            dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
            dbObjParams.put("edate", getNowTimeStamp(d));
        }

        final int totalEmergencyCount = emergencyService.seletEmergencyCount(dbObjParams);
        final List<HashMap<String, Object>> emergencyList = emergencyService.selectEmergency(dbObjParams);

        jObj.put("draw",draw);
        jObj.put("recordsTotal", totalEmergencyCount);
        jObj.put("recordsFiltered", totalEmergencyCount);
        jObj.put("data",emergencyList);

        return jObj;


    }
}
