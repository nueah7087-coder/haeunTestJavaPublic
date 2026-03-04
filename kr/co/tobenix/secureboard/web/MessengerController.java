package kr.co.tobenix.secureboard.web;

import kr.co.tobenix.secureboard.service.AccountService;
import kr.co.tobenix.secureboard.service.AnalysisResultsDetailService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import kr.co.tobenix.secureboard.util.HttpClientUtil;
import org.apache.commons.lang.ObjectUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

@Controller
@RequestMapping("/messenger")
public class MessengerController {

    @Autowired
    private AccountService accountService;
    @Autowired
    private AnalysisResultsDetailService analysisResultsDetailService;

    /**
     * 요청 URL: http://172./msg/sendMessage.do
     * HTTP POST 방식
     *
     * 필수 파라미터:
     *
     * @param userId    - 쪽지 요청자의 그룹웨어 사번 입력 (길이: 100)
     *                  - 필수
     *
     * @param rcvId     - 쪽지를 받을 대상자의 그룹웨어 사번 입력 (길이: 100)
     *                  - 필수
     *                  - 다수의 대상에게 전달 시 사번을 콤마(,)로 구분하여 입력
     *                  - 최대 50명까지 권장
     *
     * @param msg       - 쪽지에 보낼 메시지 내용 입력 (길이: 4000)
     *                  - 필수
     *                  - 줄바꿈 적용 시 <textarea> 적용 후 Enter로 줄바꿈 가능
     *
     * @param msgType   - 메시지 구분 코드 입력 (길이: 1)
     *                  - 필수
     *                  - 해당 값에 1을 입력
     *                  - 코드에 다른 숫자가 입력될 경우 자동으로 1로 적용됨
     *
     * 선택 파라미터:
     *
     * @param Chnl_type_clcd - 시스템 고유 구분 코드 (길이: 8)
     *                       - 선택
     *                       - 쪽지 전달자의 고유코드를 넣어서 전달
     *                       - 해당 코드로 Web API 전달 사항 확인 및 부서 상담원 확인 가능
     *                       - 광주은행 명명규칙 KJCOMO_XXXX (X는 숫자, 영문 가능)
     */
    @ResponseBody
    @RequestMapping("/")
    public JSONObject sendMessenger(HttpServletRequest request, @RequestParam HashMap<String,Object> params) {
        return null;
    }

    /**
     * 요청 URL: http://172./servlet/AnnounceService ( @Param ANNOUNCEURL )
     * HTTP POST 방식
     *
     * 필수 파라미터:
     *
     * @param SRV_CODE      - 알림 요청 시스템의 고유코드 (길이: 8)
     *                      - 필수
     *                      - 해당 코드로 Web API 전달 사항 확인 및 부하 시스템 확인 가능
     *                      - 광주은행 명명규칙 KJCOMO_XXXX (X는 숫자, 영문 가능)
     *
     * @param RECIPIENT     - 알림을 받을 대상자의 그룹웨어 사번 입력 (길이: 100)
     *                      - 필수
     *                      - 다수의 대상에게 전달 시 사번을 콤마(,)로 구분하여 입력
     *                      - 최대 100명까지 권장
     *
     * @param SEND          - 알림을 전달하는 대상자의 그룹웨어 사번 입력 (길이: 100)
     *                      - 필수
     *                      - 광주은행 AS-IS 메신저에서 사용하던 항목이기에 유지되는 항목 (표준)
     *
     * 선택 파라미터:
     *
     * @param SENDER_ALIAS  - 알림을 전달하는 대상자의 이름 입력 (길이: 25)
     *                      - 선택
     *                      - 광주은행 AS-IS 메신저에서 사용하던 항목이기에 유지되는 항목 (표준)
     *
     * @param TITLE         - 알림 제목 입력 (길이: 11)
     *                      - 선택
     *                      - 제목은 한글 기준 11자까지 표준
     *
     * @param BODY          - 알림에 보낼 메시지 내용 입력 (길이: 36)
     *                      - 선택
     *                      - 알림에 줄바꿈은 불가
     *                      - 본문은 한글 기준 36자까지 표준
     *
     * @param LINKURL       - 알림을 클릭하면 띄워질 Web page URL 주소 입력 (길이: 255)
     *                      - 선택
     */
    @ResponseBody
    @RequestMapping("/alert")
    public JSONObject sendAlert(HttpServletRequest request, @RequestBody HashMap<String,Object> params) {
        if(!CommonUtils.isAuthorizedUser(request)) {
            return null;
        }

        JSONObject jObj = new JSONObject();

        String SRV_CODE = ObjectUtils.toString(params.get("SRV_CODE")).trim();
        String RECIPIENT_UID = ObjectUtils.toString(params.get("RECIPIENT_UID")).trim();
        String RECIPIENT = accountService.findIdByUId(RECIPIENT_UID);
        if(RECIPIENT == null) {
            jObj.put("message","알림 수신자의 사번을 조회 할 수 없습니다.");
            return jObj;
        }

        HttpSession session = request.getSession();

        String SEND = ObjectUtils.toString(session.getAttribute("userID")).trim();

        String SENDER_ALIAS = accountService.findNameByUserid(SEND);
        if(SENDER_ALIAS == null) {
            jObj.put("message","알림 발신자의 이름을 조회 할 수 없습니다.");
            return jObj;
        }

        String TITLE = ObjectUtils.toString(params.get("TITLE")).trim();
        String BODY = ObjectUtils.toString(params.get("BODY")).trim();
        String LINKURL = ObjectUtils.toString(params.get("LINKURL")).trim();
        String ANNOUNCEURL = ObjectUtils.toString(params.get("ANNOUNCEURL")).trim();

        HashMap<String,Object> alertParams = new HashMap<>();
        alertParams.put("SRV_CODE",SRV_CODE);
        alertParams.put("RECIPIENT",RECIPIENT);
        alertParams.put("SEND",SEND);
        alertParams.put("SENDER_ALIAS",SENDER_ALIAS);
        alertParams.put("TITLE",TITLE);
        alertParams.put("BODY",BODY);
        alertParams.put("LINKURL",LINKURL);

        HttpClientUtil hcu = new HttpClientUtil();
        System.out.println("sending .. ");
        System.out.println(alertParams.toString());
        System.out.println("ANNOUNCE URL :" + ANNOUNCEURL);
        hcu.sendPost(ANNOUNCEURL,alertParams);

        jObj.put("message","success");
        return jObj;
    }

    @ResponseBody
    @RequestMapping("/alert/approval")
    public JSONObject sendAlertApproval(HttpServletRequest request, @RequestBody HashMap<String,Object> params) {
        if(!CommonUtils.isAuthorizedUser(request)) {
            return null;
        }

        JSONObject jObj = new JSONObject();

        String SRV_CODE = ObjectUtils.toString(params.get("SRV_CODE")).trim();
//        String RECIPIENT_UID = ObjectUtils.toString(params.get("RECIPIENT_UID")).trim();
//        String RECIPIENT = accountService.findIdByUId(RECIPIENT_UID);
        String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
        String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
        String RECIPIENT = null;
        if("0".equals(B_BUILDTYPE)){
            RECIPIENT = analysisResultsDetailService.findUserIdByFlId(FL_ID);
        }else if("1".equals(B_BUILDTYPE)){
            RECIPIENT = analysisResultsDetailService.findUserIdByJFlId(FL_ID);
        }

        if(RECIPIENT == null) {
            jObj.put("message","알림 수신자의 사번을 조회 할 수 없습니다.");
            return jObj;
        }

        HttpSession session = request.getSession();

        String SEND = ObjectUtils.toString(session.getAttribute("userID")).trim();

        String SENDER_ALIAS = accountService.findNameByUserid(SEND);
        if(SENDER_ALIAS == null) {
            jObj.put("message","알림 발신자의 이름을 조회 할 수 없습니다.");
            return jObj;
        }

        String TITLE = ObjectUtils.toString(params.get("TITLE")).trim();
        String BODY = ObjectUtils.toString(params.get("BODY")).trim();
        String LINKURL = ObjectUtils.toString(params.get("LINKURL")).trim();
        String ANNOUNCEURL = ObjectUtils.toString(params.get("ANNOUNCEURL")).trim();

        HashMap<String,Object> alertParams = new HashMap<>();
        alertParams.put("SRV_CODE",SRV_CODE);
        alertParams.put("RECIPIENT",RECIPIENT);
        alertParams.put("SEND",SEND);
        alertParams.put("SENDER_ALIAS",SENDER_ALIAS);
        alertParams.put("TITLE",TITLE);
        alertParams.put("BODY",BODY);
        alertParams.put("LINKURL",LINKURL);

        HttpClientUtil hcu = new HttpClientUtil();
        System.out.println("sending .. ");
        System.out.println(alertParams.toString());
        System.out.println("ANNOUNCE URL :" + ANNOUNCEURL);
        hcu.sendPost(ANNOUNCEURL,alertParams);

        jObj.put("message","success");
        return jObj;
    }

    @ResponseBody
    @RequestMapping("/alert/approval/inprogress")
    public JSONObject sendAlertApprovalInprogress(HttpServletRequest request, @RequestBody HashMap<String,Object> params) {
        if(!CommonUtils.isAuthorizedUser(request)) {
            return null;
        }
        JSONObject jObj = new JSONObject();

        String SRV_CODE = ObjectUtils.toString(params.get("SRV_CODE")).trim();
        String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();

        // 데이터 Parsing
        String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
        JSONParser jsonParser = new JSONParser();
        ArrayList<String> dataList = new ArrayList<String>();
        try {
            JSONArray jsonArr = (JSONArray) jsonParser.parse(dataStr);
            for (Object object : jsonArr) {
                JSONObject jsonObject = (JSONObject) object;
                dataList.add(jsonObject.get("FD_ID").toString());
            }

        } catch (ParseException e) {
            System.out.println(e.getMessage());
            System.out.println(e.toString());
        }

        if(dataList.size() == 0){ return null; }
        Collections.sort(dataList);

//        String RECIPIENT = null;
        List<String> RECIPIENT_LIST = new ArrayList<>();
        HashMap<String,Object> dbObjParams = new HashMap<>();
        dbObjParams.put("dataList",dataList);
        if("0".equals(B_BUILDTYPE)){
            RECIPIENT_LIST = analysisResultsDetailService.findUserIdListByFdIdList(dbObjParams);
        }else if("1".equals(B_BUILDTYPE)){
            RECIPIENT_LIST = analysisResultsDetailService.findUserIdListByJFdIdList(dbObjParams);
        }

        if(RECIPIENT_LIST.isEmpty()) {
            jObj.put("message","알림 수신자의 사번을 조회 할 수 없습니다.");
            return jObj;
        }

        HttpSession session = request.getSession();

        String SEND = ObjectUtils.toString(session.getAttribute("userID")).trim();

        String SENDER_ALIAS = accountService.findNameByUserid(SEND);
        if(SENDER_ALIAS == null) {
            jObj.put("message","알림 발신자의 이름을 조회 할 수 없습니다.");
            return jObj;
        }

        String TITLE = ObjectUtils.toString(params.get("TITLE")).trim();
        String BODY = ObjectUtils.toString(params.get("BODY")).trim();
        String LINKURL = ObjectUtils.toString(params.get("LINKURL")).trim();
        String ANNOUNCEURL = ObjectUtils.toString(params.get("ANNOUNCEURL")).trim();

        HashMap<String,Object> alertParams = new HashMap<>();
        alertParams.put("SRV_CODE",SRV_CODE);
//        alertParams.put("RECIPIENT",RECIPIENT);
        alertParams.put("SEND",SEND);
        alertParams.put("SENDER_ALIAS",SENDER_ALIAS);
        alertParams.put("TITLE",TITLE);
        alertParams.put("BODY",BODY);
        alertParams.put("LINKURL",LINKURL);

        HttpClientUtil hcu = new HttpClientUtil();

        RECIPIENT_LIST.stream().distinct().forEach( RECIPIENT -> {
            alertParams.put("RECIPIENT",RECIPIENT);
            hcu.sendPost(ANNOUNCEURL,alertParams);
        });

        jObj.put("message","success");
        return jObj;
    }

    @ResponseBody
    @RequestMapping("/alert/reject")
    public JSONObject sendAlertReject(HttpServletRequest request, @RequestBody HashMap<String,Object> params) {
        if(!CommonUtils.isAuthorizedUser(request)) {
            return null;
        }

        JSONObject jObj = new JSONObject();

        String SRV_CODE = ObjectUtils.toString(params.get("SRV_CODE")).trim();
        String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
        String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
        String RECIPIENT = null;
        if("0".equals(B_BUILDTYPE)){
            RECIPIENT = analysisResultsDetailService.findUserIdByFlId(FL_ID);
        }else if("1".equals(B_BUILDTYPE)){
            RECIPIENT = analysisResultsDetailService.findUserIdByJFlId(FL_ID);
        }

        if(RECIPIENT == null) {
            jObj.put("message","알림 수신자의 사번을 조회 할 수 없습니다.");
            return jObj;
        }

        HttpSession session = request.getSession();

        String SEND = ObjectUtils.toString(session.getAttribute("userID")).trim();

        String SENDER_ALIAS = accountService.findNameByUserid(SEND);
        if(SENDER_ALIAS == null) {
            jObj.put("message","알림 발신자의 이름을 조회 할 수 없습니다.");
            return jObj;
        }

        String TITLE = ObjectUtils.toString(params.get("TITLE")).trim();
        String BODY = ObjectUtils.toString(params.get("BODY")).trim();
        String LINKURL = ObjectUtils.toString(params.get("LINKURL")).trim();
        String ANNOUNCEURL = ObjectUtils.toString(params.get("ANNOUNCEURL")).trim();

        HashMap<String,Object> alertParams = new HashMap<>();
        alertParams.put("SRV_CODE",SRV_CODE);
        alertParams.put("RECIPIENT",RECIPIENT);
        alertParams.put("SEND",SEND);
        alertParams.put("SENDER_ALIAS",SENDER_ALIAS);
        alertParams.put("TITLE",TITLE);
        alertParams.put("BODY",BODY);
        alertParams.put("LINKURL",LINKURL);

        HttpClientUtil hcu = new HttpClientUtil();
        System.out.println("sending .. ");
        System.out.println(alertParams.toString());
        System.out.println("ANNOUNCE URL :" + ANNOUNCEURL);
        hcu.sendPost(ANNOUNCEURL,alertParams);

        jObj.put("message","success");
        return jObj;
    }

    @ResponseBody
    @RequestMapping("/alert/reject/inprogress")
    public JSONObject sendAlertRejectInprogress(HttpServletRequest request, @RequestBody HashMap<String,Object> params) {
        if(!CommonUtils.isAuthorizedUser(request)) {
            return null;
        }
        JSONObject jObj = new JSONObject();

        String SRV_CODE = ObjectUtils.toString(params.get("SRV_CODE")).trim();
        String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();

        // 데이터 Parsing
        String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
        JSONParser jsonParser = new JSONParser();
        ArrayList<String> dataList = new ArrayList<String>();
        try {
            JSONArray jsonArr = (JSONArray) jsonParser.parse(dataStr);
            for (Object object : jsonArr) {
                JSONObject jsonObject = (JSONObject) object;
                dataList.add(jsonObject.get("FD_ID").toString());
            }

        } catch (ParseException e) {
            System.out.println(e.getMessage());
            System.out.println(e.toString());
        }

        if(dataList.size() == 0){ return null; }
        Collections.sort(dataList);

//        String RECIPIENT = null;
        List<String> RECIPIENT_LIST = new ArrayList<>();
        HashMap<String,Object> dbObjParams = new HashMap<>();
        dbObjParams.put("dataList",dataList);
        if("0".equals(B_BUILDTYPE)){
            RECIPIENT_LIST = analysisResultsDetailService.findUserIdListByFdIdList(dbObjParams);
        }else if("1".equals(B_BUILDTYPE)){
            RECIPIENT_LIST = analysisResultsDetailService.findUserIdListByJFdIdList(dbObjParams);
        }

        if(RECIPIENT_LIST.isEmpty()) {
            jObj.put("message","알림 수신자의 사번을 조회 할 수 없습니다.");
            return jObj;
        }

        HttpSession session = request.getSession();

        String SEND = ObjectUtils.toString(session.getAttribute("userID")).trim();

        String SENDER_ALIAS = accountService.findNameByUserid(SEND);
        if(SENDER_ALIAS == null) {
            jObj.put("message","알림 발신자의 이름을 조회 할 수 없습니다.");
            return jObj;
        }

        String TITLE = ObjectUtils.toString(params.get("TITLE")).trim();
        String BODY = ObjectUtils.toString(params.get("BODY")).trim();
        String LINKURL = ObjectUtils.toString(params.get("LINKURL")).trim();
        String ANNOUNCEURL = ObjectUtils.toString(params.get("ANNOUNCEURL")).trim();

        HashMap<String,Object> alertParams = new HashMap<>();
        alertParams.put("SRV_CODE",SRV_CODE);
//        alertParams.put("RECIPIENT",RECIPIENT);
        alertParams.put("SEND",SEND);
        alertParams.put("SENDER_ALIAS",SENDER_ALIAS);
        alertParams.put("TITLE",TITLE);
        alertParams.put("BODY",BODY);
        alertParams.put("LINKURL",LINKURL);

        HttpClientUtil hcu = new HttpClientUtil();

        RECIPIENT_LIST.stream().distinct().forEach( RECIPIENT -> {
            alertParams.put("RECIPIENT",RECIPIENT);
            hcu.sendPost(ANNOUNCEURL,alertParams);
        });

        jObj.put("message","success");
        return jObj;
    }

    @RequestMapping("/test")
    public void test(HttpServletRequest request, @RequestParam HashMap<String,Object> params) {
        System.out.println("====== TEST MESSENGER ANNOUNCE ======");
        System.out.println(params.toString());
        System.out.println("****** TEST MESSENGER ANNOUNCE ******");
    }
}
