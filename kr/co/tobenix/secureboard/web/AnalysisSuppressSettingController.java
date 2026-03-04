package kr.co.tobenix.secureboard.web;

import kr.co.tobenix.secureboard.service.AnalysisResultsDetailService;
import kr.co.tobenix.secureboard.service.AnalysisSuppressSettingService;
import kr.co.tobenix.secureboard.service.ConfigureService;
import kr.co.tobenix.secureboard.service.ProjectManagementsService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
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


/**
 * @Description	시큐어보드 > 분석결과 조회 > 분석결과 상세내역(사용자, 관리자)
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class AnalysisSuppressSettingController {
	
	private final static Logger logger = Logger.getLogger(AnalysisSuppressSettingController.class);
	
	@Resource(name="analysisSuppressSettingService")
	private AnalysisSuppressSettingService analysisSuppressSettingService;

    @Resource(name="analysisResultsDetailService")
    private AnalysisResultsDetailService analysisResultsDetailService;

	@Autowired
	private ProjectManagementsService projectManagementsService;

	@Autowired
	private ConfigureService configureService;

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
	
	@RequestMapping(value="/AnalysisSuppressSetting")
	public String AnalysisSuppressSetting(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {
		
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }
		
		int defaultPageRows = 10;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("defaultPageRows")).trim())){
			defaultPageRows = Integer.parseInt(ObjectUtils.toString(params.get("defaultPageRows")).trim());
		}

		int currentPageNo = 1;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
			currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
		}
				
		// Search Filter
		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
		String searchName = ObjectUtils.toString(params.get("searchName")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchName")).trim();
		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();
		String searchExceptionStatus = ObjectUtils.toString(params.get("searchExceptionStatus")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchExceptionStatus")).trim();


		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		String sdate = ObjectUtils.toString(params.get("sdate")).trim();
		String edate = ObjectUtils.toString(params.get("edate")).trim();
		if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
			dbObjParams.put("sdate", sdate + " 00:00:00");
			model.addAttribute("sdate", sdate);
			dbObjParams.put("edate", edate + " 23:59:59");
			model.addAttribute("edate", edate);
		}
		else
		{
			Date d = new Date();
			dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
			dbObjParams.put("edate", getNowTimeStamp(d));
		}

		if( "-".equals(searchLevel))
		{
			searchLevel = null;
		}

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		Map<String, String> searchFilter = new HashMap<>();
		searchFilter.put("U_ID", UID);
		searchFilter.put("searchFortifyID", searchFortifyID);
		searchFilter.put("searchName", searchName);
		searchFilter.put("searchLevel", searchLevel);
		searchFilter.put("searchCategory", searchCategory);
		searchFilter.put("searchDomain", searchDomain);
		searchFilter.put("searchDivision", searchDivision);
		searchFilter.put("searchExceptionStatus", searchExceptionStatus);
		searchFilter.put("searchFilePath", searchFilePath);
		
		model.addAttribute("searchFilter", searchFilter);

		dbObjParams.put("U_ID", searchFilter.get("U_ID"));
		dbObjParams.put("FD_ANALYSISIID", searchFilter.get("searchFortifyID"));
		dbObjParams.put("NAME", searchFilter.get("searchName"));
		dbObjParams.put("FD_LEVEL", searchFilter.get("searchLevel"));
		dbObjParams.put("CATEGORY", searchFilter.get("searchCategory"));
		dbObjParams.put("FD_FPATH", searchFilter.get("searchFilePath"));
		dbObjParams.put("FD_DOMAIN", searchFilter.get("searchDomain"));
		dbObjParams.put("FD_DIVISION", searchFilter.get("searchDivision"));
		dbObjParams.put("FS_EXCEPTION_STATUS", searchFilter.get("searchExceptionStatus"));
		dbObjParams.put("sdate", searchFilter.get("sdate"));
		dbObjParams.put("edate", searchFilter.get("edate"));


		// 사용자
//		if(userLevel.equals("0")){
//
//			ArrayList<HashMap<String, Object>> selectFprDetail = analysisSuppressSettingService.selectSuppressList(dbObjParams);
//
//			model.addAttribute("selectFprDetail", selectFprDetail);
//
//		}
//		// 팀관리자
//		else if(userLevel.equals("2")) {
//
//			try
//			{
//				//본인에게 요청이 들어온 예외요청
//				//ArrayList<HashMap<String, Object>> selectFprDetail = analysisSuppressSettingService.selectLeaderSuppressList(dbObjParams);
//				//본인이 요청한 예외요청
//				ArrayList<HashMap<String, Object>> selectFprDetail = analysisSuppressSettingService.selectSuppressList(dbObjParams);
//
//				//합치기
//				//for(HashMap<String,Object> list : selectLeaderFprDetail){
//				//	selectFprDetail.add(list);
//				//}
//
//				model.addAttribute("selectFprDetail", selectFprDetail);
//
//			}
//			catch (Exception ex)
//			{
//				logger.error(ex.toString());
//			}
//
//
//		}
//		//관리자
//		else if(userLevel.equals("1")) {
//
//			try
//			{
//
//				ArrayList<HashMap<String, Object>> selectFprDetail = analysisSuppressSettingService.selectAdminSuppressList(dbObjParams);
//
//				model.addAttribute("selectFprDetail", selectFprDetail);
//
//			}
//			catch (Exception ex)
//			{
//				logger.error(ex.toString());
//			}
//
//
//		}
//
//
//
//

		
		String page = CommonUtils.getPage(req, "AnalysisSuppressSetting");


		return page;
	}

    @ResponseBody
    @RequestMapping(value="/AnalysisSuppress/CancelSuppress", method=RequestMethod.POST)
    public JSONObject CancelSuppress(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){ return null; }


        String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();

        HttpSession session = req.getSession();
        String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

        JSONArray jDataArr = new JSONArray();
        JSONParser jsonParser = new JSONParser();

        try {
            jDataArr = (JSONArray) jsonParser.parse(dataStr);
        } catch (ParseException e) {
            logger.error(e.getMessage());
        }

        ArrayList<HashMap<String, Object>> dataList = new ArrayList<HashMap<String, Object>>(jDataArr);
        if(dataList.size() == 0){ return null; }

        HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
        HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();


        logger.info(jDataArr);

        for(HashMap<String, Object> dataListMap : dataList) {

            String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();

            dbObjParams.clear();
            dbObjParams.put("FD_ID", FD_ID);

            HashMap<String, Object> SuppressInfo = analysisSuppressSettingService.selectSuppressInfo(dbObjParams);


            if( SuppressInfo != null )
            {

                try
                {

                    String FL_ID = ObjectUtils.toString(SuppressInfo.get("FL_ID").toString());

                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_ID", FD_ID);
                    dbObjParams.put("EXCEPTION_STATUS", "40");


					analysisSuppressSettingService.updateFprSupressCancel(dbObjParams);

                    // 결재 로그 남긴다.
                    dbHistoryParams.clear();
                    dbHistoryParams.put("FL_ID", FL_ID);
                    dbHistoryParams.put("FD_ID", FD_ID);
                    dbHistoryParams.put("APPROVAL_STATUS", "40");
                    dbHistoryParams.put("APPROVAL_USER", UID);
                    dbHistoryParams.put("REQUEST_REASON", "");
                    dbHistoryParams.put("REJECT_REASON", "");

                    analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);

                }
                catch (Exception ex)
                {
                    logger.error(ex.toString());
                }

            }



        }

        JSONObject jObj = new JSONObject();
        return jObj;
    }

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/RejectSuppress", method=RequestMethod.POST)
	public JSONObject RejectSuppress(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }


		String REJECT_REASON = ObjectUtils.toString(params.get("REJECT_REASON")).trim();
		if(StringUtils.isEmpty(REJECT_REASON)){ return null; }


		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();

		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}

		ArrayList<HashMap<String, Object>> dataList = new ArrayList<HashMap<String, Object>>(jDataArr);
		if(dataList.size() == 0){ return null; }

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();


		logger.info(jDataArr);

		for(HashMap<String, Object> dataListMap : dataList) {

			String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();

			dbObjParams.clear();
			dbObjParams.put("FD_ID", FD_ID);

			HashMap<String, Object> SuppressInfo = analysisSuppressSettingService.selectSuppressInfo(dbObjParams);


			if( SuppressInfo != null )
			{

				try
				{

					String FL_ID = ObjectUtils.toString(SuppressInfo.get("FL_ID").toString());

					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("EXCEPTION_STATUS", "20");
					dbObjParams.put("APPROVAL_RESULT", "20");
					dbObjParams.put("REJECT_REASON", REJECT_REASON);


					analysisSuppressSettingService.updateFprSupressReject(dbObjParams);

					// 결재 로그 남긴다.
					dbHistoryParams.clear();
					dbHistoryParams.put("FL_ID", FL_ID);
					dbHistoryParams.put("FD_ID", FD_ID);
					dbHistoryParams.put("APPROVAL_STATUS", "20");
					dbHistoryParams.put("APPROVAL_USER", UID);
					dbHistoryParams.put("REQUEST_REASON", "");
					dbHistoryParams.put("REJECT_REASON", REJECT_REASON);

					analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);

				}
				catch (Exception ex)
				{
					logger.error(ex.toString());
				}

			}



		}

		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/ConfirmSuppress", method=RequestMethod.POST)
	public JSONObject ConfirmSuppress(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }


		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();

		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}

		ArrayList<HashMap<String, Object>> dataList = new ArrayList<HashMap<String, Object>>(jDataArr);
		if(dataList.size() == 0){ return null; }

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();


		logger.info(jDataArr);

		for(HashMap<String, Object> dataListMap : dataList) {

			String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();

			dbObjParams.clear();
			dbObjParams.put("FD_ID", FD_ID);

			HashMap<String, Object> SuppressInfo = analysisSuppressSettingService.selectSuppressInfo(dbObjParams);


			if( SuppressInfo != null )
			{

				try
				{

					String FL_ID = ObjectUtils.toString(SuppressInfo.get("FL_ID").toString());

                    String B_ID = analysisResultsDetailService.getBuildBID(FL_ID);

					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);

                    if(ObjectUtils.toString(dataListMap.get("FD_IS_SUPPRESS")).equals("Y")){
                        dbObjParams.put("FD_SUPPRESS", "1");
                        dbObjParams.put("FD_SUPPRESS_COMMENTS", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
                        dbObjParams.put("FD_SUPPRESS_REGDATE", CommonUtils.getNowTimeStamp());
                        dbObjParams.put("FD_ANALYSISIID", analysisResultsDetailService.selectFprDetailIIDSuppress(FD_ID));
                    } else {
                        dbObjParams.put("FD_SUPPRESS", "0");
                        dbObjParams.put("FD_SUPPRESS_COMMENTS", "");
                        dbObjParams.put("FD_SUPPRESS_REGDATE", "");
                    }
                    analysisResultsDetailService.updateFprDetailSuppress(dbObjParams);

                    //	각 B_ID에 엮여있는 TB_FPRDETAIL의 IID값들에 대해 모두 취약점 동기
                    String FD_ANALYSISIID = analysisResultsDetailService.selectFprDetailIIDSuppress(FD_ID);
                    dbObjParams.put("FD_ANALYSISIID", FD_ANALYSISIID);
                    dbObjParams.put("B_ID", B_ID);
                    analysisResultsDetailService.updateFprDetailSuppressAll(dbObjParams);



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
                    dbObjParams.put("FL_CRITICALCNT", CriticalCnt);
                    dbObjParams.put("FL_HIGHCNT", HighCnt);
                    dbObjParams.put("FL_MEDIUMCNT", MediumCnt);
                    dbObjParams.put("FL_LOWCNT", LowCnt);
                    analysisResultsDetailService.updateLevelCnt(dbObjParams);

                    if(CriticalCnt == 0 && HighCnt == 0 && MediumCnt == 0 && LowCnt == 0){
                        //	가장 최근의 FL_ID의 Critical, High, Medium, Low = 0 일 경우 해당 B_BID 는 더 이상 사용 불가능
                        dbObjParams.clear();
                        dbObjParams.put("B_USEYN", "N");
                        dbObjParams.put("FL_ID", FL_ID);
                        analysisResultsDetailService.updateBuildUseYN(dbObjParams);
                    } else {
                        //	사용 가능으로 변경
                        dbObjParams.clear();
                        dbObjParams.put("B_USEYN", "Y");
                        dbObjParams.put("FL_ID", FL_ID);
                        analysisResultsDetailService.updateBuildUseYN(dbObjParams);
                    }


                    dbObjParams.clear();
                    dbObjParams.put("FL_ID", FL_ID);
                    dbObjParams.put("FD_ID", FD_ID);
                    dbObjParams.put("APPROVAL_USER", UID);
                    dbObjParams.put("EXCEPTION_STATUS", "20");
                    dbObjParams.put("APPROVAL_RESULT", "10");
                    dbObjParams.put("REJECT_REASON", "");


					analysisSuppressSettingService.updateFprSupressReject(dbObjParams);


					// 결재 로그 남긴다.
					dbHistoryParams.clear();
					dbHistoryParams.put("FL_ID", FL_ID);
					dbHistoryParams.put("FD_ID", FD_ID);
					dbHistoryParams.put("APPROVAL_STATUS", "10");
					dbHistoryParams.put("APPROVAL_USER", UID);
					dbHistoryParams.put("REQUEST_REASON", "");
					dbHistoryParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);

				}
				catch (Exception ex)
				{
					logger.error(ex.toString());
				}

			}



		}

		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@RequestMapping(value="/AnalysisSuppressSelf")
	public String AnalysisSuppressSelf(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {

//		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
//		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }
//
//		int defaultPageRows = 10;
//		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("defaultPageRows")).trim())){
//			defaultPageRows = Integer.parseInt(ObjectUtils.toString(params.get("defaultPageRows")).trim());
//		}
//
//		int currentPageNo = 1;
//		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
//			currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
//		}
//
//		// Search Filter
//		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
//		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
//		String searchName = ObjectUtils.toString(params.get("searchName")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchName")).trim();
//		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
//		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
//		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
//		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();
//
//		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
//
//		String sdate = ObjectUtils.toString(params.get("sdate")).trim();
//		String edate = ObjectUtils.toString(params.get("edate")).trim();
//		if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
//			dbObjParams.put("sdate", sdate + " 00:00:00");
//			model.addAttribute("sdate", sdate);
//			dbObjParams.put("edate", edate + " 23:59:59");
//			model.addAttribute("edate", edate);
//		}
//		else
//		{
//			Date d = new Date();
//			dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
//			dbObjParams.put("edate", getNowTimeStamp(d));
//		}
//
//		if( "-".equals(searchLevel))
//		{
//			searchLevel = null;
//		}
//
//		HttpSession session = req.getSession();
//		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
//		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
//
//
//		Map<String, String> searchFilter = new HashMap<>();
//		searchFilter.put("U_ID", UID);
//		searchFilter.put("searchFortifyID", searchFortifyID);
//		searchFilter.put("searchLevel", searchLevel);
//		searchFilter.put("searchName", searchName);
//		searchFilter.put("searchCategory", searchCategory);
//		searchFilter.put("searchDomain", searchDomain);
//		searchFilter.put("searchDivision", searchDivision);
//		searchFilter.put("searchFilePath", searchFilePath);
//
//		model.addAttribute("searchFilter", searchFilter);
//
//
//
//		dbObjParams.put("U_ID", searchFilter.get("U_ID"));
//		dbObjParams.put("FD_ANALYSISIID", searchFilter.get("searchFortifyID"));
//		dbObjParams.put("FD_LEVEL", searchFilter.get("searchLevel"));
//		dbObjParams.put("NAME", searchFilter.get("searchName"));
//		dbObjParams.put("CATEGORY", searchFilter.get("searchCategory"));
//		dbObjParams.put("FD_FPATH", searchFilter.get("searchFilePath"));
//		dbObjParams.put("FD_DOMAIN", searchFilter.get("searchDomain"));
//		dbObjParams.put("FD_DIVISION", searchFilter.get("searchDivision"));
//
//
//
//		// 팀관리자
//		if(userLevel.equals("2")) {
//
//			//logger.info("userLevel : " + userLevel);
//
//			try
//			{
//
//				ArrayList<HashMap<String, Object>> selectFprDetail = analysisSuppressSettingService.selectLeaderSuppressSelfList(dbObjParams);
//
//				model.addAttribute("selectFprDetail", selectFprDetail);
//
//			}
//			catch (Exception ex)
//			{
//				logger.error(ex.toString());
//			}
//
//
//		}
//		//관리자
//		else if(userLevel.equals("1")) {
//
//			//logger.info("userLevel : " + userLevel);
//
//			try
//			{
//
//				dbObjParams.remove("U_ID");
//
//				ArrayList<HashMap<String, Object>> selectFprDetail = analysisSuppressSettingService.selectLeaderSuppressSelfList(dbObjParams);
//
//				model.addAttribute("selectFprDetail", selectFprDetail);
//
//			}
//			catch (Exception ex)
//			{
//				logger.error(ex.toString());
//			}
//
//
//		}else if(userLevel.equals("0")){
//			try
//			{
//
//				ArrayList<HashMap<String, Object>> selectFprDetail = analysisSuppressSettingService.selectLeaderSuppressSelfList(dbObjParams);
//
//				model.addAttribute("selectFprDetail", selectFprDetail);
//
//			}
//			catch (Exception ex)
//			{
//				logger.error(ex.toString());
//			}
//		}
//
//
//
//		model.addAttribute("pageIndex", currentPageNo);
//

		String page = CommonUtils.getPage(req, "AnalysisSuppressSelf");

//		logger.info("page : " + page);

		return page;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/CancelSuppressSelf", method=RequestMethod.POST)
	public JSONObject CancelSuppressSelf(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }


		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();

		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}

		ArrayList<HashMap<String, Object>> dataList = new ArrayList<HashMap<String, Object>>(jDataArr);
		if(dataList.size() == 0){ return null; }

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();


		logger.info(jDataArr);

		for(HashMap<String, Object> dataListMap : dataList) {

			String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
			String B_BUILDTYPE = ObjectUtils.toString(dataListMap.get("B_BUILDTYPE")).trim();
			String FL_ID = ObjectUtils.toString(dataListMap.get("FL_ID")).trim();


			if(B_BUILDTYPE.equals("1")){

				try
				{

					String B_ID = analysisResultsDetailService.getJunsuBuildBID(FL_ID);


					//	TB_FPRDETAIL 취약점 예외처리 내용 수정
					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);

					dbObjParams.put("FD_SUPPRESS", "0");
					dbObjParams.put("FD_SUPPRESS_COMMENTS", "");
					dbObjParams.put("FD_SUPPRESS_REGDATE", "");

					analysisResultsDetailService.updateJunsuFprDetailSuppress(dbObjParams);

					//	각 B_ID에 엮여있는 TB_JUNSU_FPRDETAIL의 IID값들에 대해 모두 취약점 동기
					String FD_ANALYSISIID = analysisResultsDetailService.selectJunsuFprDetailIIDSuppress(FD_ID);
					dbObjParams.put("FD_ANALYSISIID", FD_ANALYSISIID);
					dbObjParams.put("B_ID", B_ID);
					analysisResultsDetailService.updateJunsuFprDetailSuppressAll(dbObjParams);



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
					dbObjParams.put("FL_CRITICALCNT", CriticalCnt);
					dbObjParams.put("FL_HIGHCNT", HighCnt);
					dbObjParams.put("FL_MEDIUMCNT", MediumCnt);
					dbObjParams.put("FL_LOWCNT", LowCnt);
					analysisResultsDetailService.updateJunsuLevelCnt(dbObjParams);

					if ((CriticalCnt == 0) && (HighCnt == 0) && (MediumCnt == 0) && (LowCnt == 0))
					{
						dbObjParams.clear();
						dbObjParams.put("B_USEYN", "N");
						dbObjParams.put("FL_ID", FL_ID);
						this.analysisResultsDetailService.updateJunsuBuildUseYN(dbObjParams);
					}
					else
					{
						dbObjParams.clear();
						dbObjParams.put("B_USEYN", "Y");
						dbObjParams.put("FL_ID", FL_ID);
						this.analysisResultsDetailService.updateJunsuBuildUseYN(dbObjParams);
					}

				}
				catch (Exception ex)
				{
					logger.error(ex.toString());
				}


			}
			else
			{
				try
				{
					String B_ID = analysisResultsDetailService.getBuildBID(FL_ID);


					//	TB_FPRDETAIL 취약점 예외처리 내용 수정
					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);

					dbObjParams.put("FD_SUPPRESS", "0");
					dbObjParams.put("FD_SUPPRESS_COMMENTS", "");
					dbObjParams.put("FD_SUPPRESS_REGDATE", "");

					analysisResultsDetailService.updateFprDetailSuppress(dbObjParams);

					//	각 B_ID에 엮여있는 TB_FPRDETAIL의 IID값들에 대해 모두 취약점 동기
					String FD_ANALYSISIID = analysisResultsDetailService.selectFprDetailIIDSuppress(FD_ID);
					dbObjParams.put("FD_ANALYSISIID", FD_ANALYSISIID);
					dbObjParams.put("B_ID", B_ID);
					analysisResultsDetailService.updateFprDetailSuppressAll(dbObjParams);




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
					dbObjParams.put("FL_CRITICALCNT", CriticalCnt);
					dbObjParams.put("FL_HIGHCNT", HighCnt);
					dbObjParams.put("FL_MEDIUMCNT", MediumCnt);
					dbObjParams.put("FL_LOWCNT", LowCnt);
					analysisResultsDetailService.updateLevelCnt(dbObjParams);

					if(CriticalCnt == 0 && HighCnt == 0 && MediumCnt == 0 && LowCnt == 0){
						//	가장 최근의 FL_ID의 Critical, High, Medium, Low = 0 일 경우 해당 B_BID 는 더 이상 사용 불가능
						dbObjParams.clear();
						dbObjParams.put("B_USEYN", "N");
						dbObjParams.put("FL_ID", FL_ID);
						analysisResultsDetailService.updateBuildUseYN(dbObjParams);
					} else {
						//	사용 가능으로 변경
						dbObjParams.clear();
						dbObjParams.put("B_USEYN", "Y");
						dbObjParams.put("FL_ID", FL_ID);
						analysisResultsDetailService.updateBuildUseYN(dbObjParams);
					}
				}
				catch (Exception ex)
				{
					logger.error(ex.toString());
				}
			}


		}

		JSONObject jObj = new JSONObject();
		return jObj;
	}


	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/searchSuppress")
	public JSONObject searchSuppress(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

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

		// 예외요청현황 조회
		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
		String searchName = ObjectUtils.toString(params.get("searchName")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchName")).trim();
		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();
		String searchExceptionStatus = ObjectUtils.toString(params.get("searchExceptionStatus")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchExceptionStatus")).trim();

		String sdate = ObjectUtils.toString(params.get("sdate")).trim();
		String edate = ObjectUtils.toString(params.get("edate")).trim();
		if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
			dbObjParams.put("sdate", sdate + " 00:00:00");
			dbObjParams.put("edate", edate + " 23:59:59");
		}
		else
		{
			Date d = new Date();
			dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
			dbObjParams.put("edate", getNowTimeStamp(d));
		}

		if( "-".equals(searchLevel))
		{
			searchLevel = null;
		}

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		dbObjParams.put("FD_ANALYSISIID", searchFortifyID);
		dbObjParams.put("NAME", searchName);
		dbObjParams.put("FD_LEVEL", searchLevel);
		dbObjParams.put("CATEGORY", searchCategory);
		dbObjParams.put("FD_FPATH", searchFilePath);
		dbObjParams.put("FD_DOMAIN", searchDomain);
		dbObjParams.put("FD_DIVISION", searchDivision);
		dbObjParams.put("FS_EXCEPTION_STATUS", searchExceptionStatus);

		ArrayList<HashMap<String, Object>> selectFprDetail = new ArrayList<>();

		int totCnt = 0;
		if(userLevel.equals("0")){
			dbObjParams.put("U_ID", UID);
			selectFprDetail = analysisSuppressSettingService.selectSuppressList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectSuppressCnt(dbObjParams);
		}
		if(userLevel.equals("2")) {
			dbObjParams.put("U_ID", UID);
			selectFprDetail = analysisSuppressSettingService.selectTeamSuppressList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectTeamSuppressListCnt(dbObjParams);
		}
		if(userLevel.equals("1")) {
			selectFprDetail = analysisSuppressSettingService.selectAdminSuppressList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectAdminSuppressCnt(dbObjParams);
		}

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",selectFprDetail);

		return jObj;

	}

//	@ResponseBody
//	@RequestMapping(value="/AnalysisSuppressSelf/searchSuppressSelf",method = RequestMethod.POST)
//	public JSONObject searchSuppressSelf(HttpServletRequest req, @RequestParam HashMap<String,Object> params){
//
//		// 사용자 검증
//		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
//		if(isAuthorizedUser == false){
//			return null;
//		}
//
//		// 리턴 객체 생성
//		JSONObject jObj = new JSONObject();
//
//		// DB접근 객체 생성
//		HashMap<String,Object> dbObjParams = new HashMap<>();
//
//		// 페이징처리 start
//		int indexStart = 1;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
//			indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
//			indexStart++;
//		}
//		dbObjParams.put("firstIndex",indexStart);
//
//		int indexEnd = 10;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
//			indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
//			indexEnd = indexStart + ( indexEnd - 1 );
//		}
//		dbObjParams.put("lastIndex",indexEnd);
//
//		int draw = 1;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
//			draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
//		}
//
//		// 예외요청현황 조회
//		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
//		String searchName = ObjectUtils.toString(params.get("searchName")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchName")).trim();
//		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
//		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
//		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
//		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
//		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();
//		String searchProjectName = ObjectUtils.toString(params.get("searchProjectName")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchProjectName")).trim();
//
//		String sdate = ObjectUtils.toString(params.get("sdate")).trim();
//		String edate = ObjectUtils.toString(params.get("edate")).trim();
//		if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
//			dbObjParams.put("sdate", sdate + " 00:00:00");
//			dbObjParams.put("edate", edate + " 23:59:59");
//		}
//		else
//		{
//			Date d = new Date();
//			dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
//			dbObjParams.put("edate", getNowTimeStamp(d));
//		}
//
//		if( "-".equals(searchLevel))
//		{
//			searchLevel = null;
//		}
//
//		HttpSession session = req.getSession();
//		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
//		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
//
//
//		dbObjParams.put("FD_ANALYSISIID", searchFortifyID);
//		dbObjParams.put("NAME", searchName);
//		dbObjParams.put("FD_LEVEL", searchLevel);
//		dbObjParams.put("CATEGORY", searchCategory);
//		dbObjParams.put("FD_FPATH", searchFilePath);
//		dbObjParams.put("FD_DOMAIN", searchDomain);
//		dbObjParams.put("FD_DIVISION", searchDivision);
//		dbObjParams.put("PROJECT_NAME",searchProjectName);
//
//		ArrayList<HashMap<String, Object>> selectFprDetail = new ArrayList<>();
//
//		int totCnt = 0;
//
//		// 책임자 = 본인 요청처리현황 (본인이 처리한현황x)
//		if(userLevel.equals("2")) {
//			dbObjParams.put("U_ID", UID);
//			selectFprDetail = analysisSuppressSettingService.selectTeamSuppressSelfList(dbObjParams);
//			totCnt = analysisSuppressSettingService.selectTeamSuppressSelfCnt(dbObjParams);
//
//		}
//		// 관리자 = 모든 예외처리현황
//		if(userLevel.equals("1")) {
//			selectFprDetail = analysisSuppressSettingService.selectLeaderSuppressSelfList(dbObjParams);
//			totCnt = analysisSuppressSettingService.selectLeaderSuppressSelfCnt(dbObjParams);
//		}
//		// 사용자 = 본인 요청처리현황
//		if(userLevel.equals("0")){
//			dbObjParams.put("U_ID", UID);
//			selectFprDetail = analysisSuppressSettingService.selectLeaderSuppressSelfList(dbObjParams);
//			totCnt = analysisSuppressSettingService.selectLeaderSuppressSelfCnt(dbObjParams);
//		}
//
//		jObj.put("draw",draw);
//		jObj.put("recordsTotal", totCnt);
//		jObj.put("recordsFiltered", totCnt);
//		jObj.put("data",selectFprDetail);
//
//		return jObj;
//
//	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSelf/searchSuppressSelf",method = RequestMethod.POST)
	public JSONObject searchSuppressSelf(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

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
//		int indexStart = 1;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
//			indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
//			indexStart++;
//		}
//		dbObjParams.put("firstIndex",indexStart);
//
//		int indexEnd = 10;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
//			indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
//			indexEnd = indexStart + ( indexEnd - 1 );
//		}
//		dbObjParams.put("lastIndex",indexEnd);
//
//		int draw = 1;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
//			draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
//		}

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

		// 예외요청현황 조회
		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
		String searchName = ObjectUtils.toString(params.get("searchName")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchName")).trim();
		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();

		String sdate = ObjectUtils.toString(params.get("sdate")).trim();
		String edate = ObjectUtils.toString(params.get("edate")).trim();
		if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
			dbObjParams.put("sdate", sdate + " 00:00:00");
			dbObjParams.put("edate", edate + " 23:59:59");
		}
		else
		{
			Date d = new Date();
			dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
			dbObjParams.put("edate", getNowTimeStamp(d));
		}

		if( "-".equals(searchLevel))
		{
			searchLevel = null;
		}

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		dbObjParams.put("FD_ANALYSISIID", searchFortifyID);
		dbObjParams.put("NAME", searchName);
		dbObjParams.put("FD_LEVEL", searchLevel);
		dbObjParams.put("CATEGORY", searchCategory);
		dbObjParams.put("FD_FPATH", searchFilePath);
		dbObjParams.put("FD_DOMAIN", searchDomain);
		dbObjParams.put("FD_DIVISION", searchDivision);

		ArrayList<HashMap<String, Object>> selectFprDetail = new ArrayList<>();

		int totCnt = 0;

		// 책임자 = 본인 요청처리현황 (본인이 처리한현황x)
		if(userLevel.equals("2")) {
			dbObjParams.put("U_ID", UID);
			selectFprDetail = analysisSuppressSettingService.selectTeamSuppressSelfList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectTeamSuppressSelfCnt(dbObjParams);

		}
		// 관리자 = 모든 예외처리현황
		if(userLevel.equals("1")) {
			selectFprDetail = analysisSuppressSettingService.selectLeaderSuppressSelfList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectLeaderSuppressSelfCnt(dbObjParams);
		}
		// 사용자 = 본인 요청처리현황
		if(userLevel.equals("0")){
			dbObjParams.put("U_ID", UID);
			selectFprDetail = analysisSuppressSettingService.selectLeaderSuppressSelfList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectLeaderSuppressSelfCnt(dbObjParams);
		}

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",selectFprDetail);

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value = "/AnalysisSuppressSetting/updateAdminComment",method = RequestMethod.POST)
	public JSONObject updateComment(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

		if(!CommonUtils.isAuthorizedUser(req)){
			return null;
		}

		final String FD_ID = ObjectUtils.toString(params.get("FD_ID")).trim();
		final String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		final String adminComment = ObjectUtils.toString(params.get("adminComment")).trim();

		HashMap<String,Object> dbObjParams = new HashMap<>();
		dbObjParams.put("FD_ID",FD_ID);
		dbObjParams.put("adminComment",adminComment);

		try{
			if("0".equals(B_BUILDTYPE)){
				analysisSuppressSettingService.updateAdminComment(dbObjParams);
			}else if("1".equals(B_BUILDTYPE)){
				analysisSuppressSettingService.updateJunsuAdminComment(dbObjParams);
			}
		}catch (Exception e){
			e.printStackTrace();
		}

		return new JSONObject();

	}


	/* BNK 시스템 요청사항 - 진행중인 예외처리를 볼 수 있는 페이지 */
	@RequestMapping(value = "/InprogressSuppress")
	public String InprogressSuppress(HttpServletRequest req,Model model){

		if(!CommonUtils.isAuthorizedUser(req)) return null;

		// 현재 사용자가 isSpecial인지 검증
		HttpSession session = req.getSession();
		String U_ID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String isSpecial = analysisResultsDetailService.isSpecialLeader(U_ID);
		model.addAttribute("isSpecial",isSpecial);

		// 모든 부서장 select
		HashMap<String,Object> dbProParams = new HashMap<>();
		List<Map<String, Object>> projectLeader = projectManagementsService.selectProjectSpecialLeaders(dbProParams);
		model.addAttribute("projectLeader", projectLeader);

		return CommonUtils.getPage(req,"InprogressSuppress");
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/searchInprogressSuppress")
	public JSONObject searchInprogressSuppress(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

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

		// 예외요청현황 조회
		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
		String searchName = ObjectUtils.toString(params.get("searchName")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchName")).trim();
		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();
		String searchExceptionStatus = ObjectUtils.toString(params.get("searchExceptionStatus")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchExceptionStatus")).trim();

		String sdate = ObjectUtils.toString(params.get("sdate")).trim();
		String edate = ObjectUtils.toString(params.get("edate")).trim();
		if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
			dbObjParams.put("sdate", sdate + " 00:00:00");
			dbObjParams.put("edate", edate + " 23:59:59");
		}
		else
		{
			Date d = new Date();
			dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
			dbObjParams.put("edate", getNowTimeStamp(d));
		}

		if( "-".equals(searchLevel))
		{
			searchLevel = null;
		}

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		dbObjParams.put("FD_ANALYSISIID", searchFortifyID);
		dbObjParams.put("NAME", searchName);
		dbObjParams.put("FD_LEVEL", searchLevel);
		dbObjParams.put("CATEGORY", searchCategory);
		dbObjParams.put("FD_FPATH", searchFilePath);
		dbObjParams.put("FD_DOMAIN", searchDomain);
		dbObjParams.put("FD_DIVISION", searchDivision);
		dbObjParams.put("FS_EXCEPTION_STATUS", searchExceptionStatus);

		ArrayList<HashMap<String, Object>> selectFprDetail = new ArrayList<>();

		int totCnt = 0;
		if(userLevel.equals("0")){
			dbObjParams.put("U_ID",UID);
			selectFprDetail = analysisSuppressSettingService.selectInprogressUserSuppressList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectInprogressUserSuppressCnt(dbObjParams);
		}
		if(userLevel.equals("2")) {
			dbObjParams.put("U_ID",UID);
			selectFprDetail = analysisSuppressSettingService.selectInprogressLeaderSuppressList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectInprogressLeaderSuppressCnt(dbObjParams);
		}
		if(userLevel.equals("1")) {
			selectFprDetail = analysisSuppressSettingService.selectInprogressAdminSuppressList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectInprogressAdminSuppressCnt(dbObjParams);
		}

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",selectFprDetail);

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value = "/AnalysisSuppressSetting/Exception/Reject",method = RequestMethod.POST)
	public JSONObject ExceptionReject(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {

		if(!CommonUtils.isAuthorizedUser(req)) return null;

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		String B_BUILDTYPE = "0"; // 전수분석 x

		String REJECT_REASON = ObjectUtils.toString(params.get("REJECT_REASON")).trim();
		if(StringUtils.isEmpty(REJECT_REASON)){ return null; }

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
			logger.error(e.getMessage());
		}

		if(dataList.size() == 0){ return null; }
		Collections.sort(dataList);

		HashMap<String, Object> dbObjParams = new HashMap<>();

		dbObjParams.put("dataList", dataList);
		dbObjParams.put("APPROVAL_USER", UID);
		dbObjParams.put("EXCEPTION_STATUS", "20");
		dbObjParams.put("APPROVAL_RESULT", "20");
		dbObjParams.put("REJECT_REASON", REJECT_REASON);

		analysisSuppressSettingService.updateExceptionProcess(dbObjParams);

		JSONObject jObj = new JSONObject();

		// 결재 로그 생성
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();

		dataList.forEach( FD_ID -> {

			dbHistoryParams.clear();
			dbHistoryParams.put("FD_ID", FD_ID);
			dbHistoryParams.put("APPROVAL_STATUS", "20");
			dbHistoryParams.put("APPROVAL_USER", UID);
			dbHistoryParams.put("REQUEST_REASON", "");
			dbHistoryParams.put("REJECT_REASON", REJECT_REASON);

			analysisSuppressSettingService.insertFprSuppressHistory(dbHistoryParams);
		});

		jObj.put("result", "success");

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/createAdminComment",method = RequestMethod.POST)
	public JSONObject createAdminComment(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			jObj.put("msg","세선이 만료됬거나 비정상적 접근입니다. 다시 로그인 해주십시오.");
			return jObj;
		}

		// 관리자 검증
		HttpSession session = req.getSession();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		if(userLevel.equals("0")){
			jObj.put("msg","관리자 혹은 책임자만 접근가능한 권한입니다.");
			return jObj;
		}

		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
		if(dataStr.isEmpty()){
			jObj.put("msg","데이터는 필수정보입니다.");
			return jObj;
		}
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		if(UID.isEmpty()){
			jObj.put("msg","로그인정보를 확인해주십시오.");
			return jObj;
		}

		// 데이터처리
		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();

		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}

		ArrayList<HashMap<String, Object>> dataList = new ArrayList<HashMap<String, Object>>(jDataArr);
		if(dataList.size() == 0){
			jObj.put("msg","JSON데이터 파싱 오류");
			return jObj;
		}

		String B_BUILDTYPE = "0";

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();

		// ADMIN_COMMENT INSERT
		if(B_BUILDTYPE.equals("0")){
			for(HashMap<String,Object> dataListMap : dataList){

				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				String ADMIN_COMMENT = ObjectUtils.toString(dataListMap.get("ADMIN_COMMENT")).trim();
				String FL_ID = analysisSuppressSettingService.getFlIdByFdId(FD_ID);

				dbObjParams.clear();
				dbObjParams.put("FL_ID", FL_ID);
				dbObjParams.put("FD_ID", FD_ID);
				dbObjParams.put("FD_ADMIN_COMMENT", ADMIN_COMMENT);
				analysisResultsDetailService.updateComments(dbObjParams);

				// 결제 로그 생성
				dbHistoryParams.clear();
				dbHistoryParams.put("FL_ID", FL_ID);
				dbHistoryParams.put("FD_ID", FD_ID);
				dbHistoryParams.put("APPROVAL_STATUS", "10");
				dbHistoryParams.put("APPROVAL_USER", UID);
				dbHistoryParams.put("REQUEST_REASON", "");
				dbHistoryParams.put("REJECT_REASON", "");
				analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);

				// 결제 로그 업데이트
				String S_ID = analysisResultsDetailService.getSID(dbObjParams);
				dbObjParams.put("S_ID",S_ID);
				analysisResultsDetailService.updateCommentsHistory(dbObjParams);

			} // End For
		}// End If

//		if(B_BUILDTYPE.equals("1")){
//			for(HashMap<String,Object> dataListMap : dataList){
//
//				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
//				String ADMIN_COMMENT = ObjectUtils.toString(dataListMap.get("ADMIN_COMMENT")).trim();
//
//				dbObjParams.clear();
//				dbObjParams.put("J_FL_ID", FL_ID);
//				dbObjParams.put("J_FD_ID", FD_ID);
//				dbObjParams.put("FD_ADMIN_COMMENT", ADMIN_COMMENT);
//				analysisResultsDetailService.updateJunsuComments(dbObjParams);
//
//				// 결제 로그 생성
//				dbHistoryParams.clear();
//				dbHistoryParams.put("FL_ID", FL_ID);
//				dbHistoryParams.put("FD_ID", FD_ID);
//				dbHistoryParams.put("APPROVAL_STATUS", "10");
//				dbHistoryParams.put("APPROVAL_USER", UID);
//				dbHistoryParams.put("REQUEST_REASON", "");
//				dbHistoryParams.put("REJECT_REASON", "");
//				analysisResultsDetailService.insertJunsuFprSuppressHistory(dbHistoryParams);
//
//				// 결제 로그 업데이트
//				String S_ID = analysisResultsDetailService.getJunsuSID(dbObjParams);
//				dbObjParams.put("S_ID",S_ID);
//				analysisResultsDetailService.updateJunsuCommentsHistory(dbObjParams);
//
//			} // End For
//		}// End If



		// 리턴
		jObj.put("msg","success");

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/selectResultDetail",method = RequestMethod.POST)
	public JSONObject selectResultDetail(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			jObj.put("msg","세선이 만료됬거나 비정상적 접근입니다. 다시 로그인 해주십시오.");
			return jObj;
		}

		String FD_ID = ObjectUtils.toString(params.get("IDX")).trim();

		jObj.put("result",analysisSuppressSettingService.selectResultDetail(FD_ID));
		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/selectCodeDetail",method = RequestMethod.POST)
	public JSONObject selectCodeDetail(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			jObj.put("msg","세선이 만료됬거나 비정상적 접근입니다. 다시 로그인 해주십시오.");
			return jObj;
		}

		String FD_ID = ObjectUtils.toString(params.get("IDX")).trim();

		jObj.put("code",analysisSuppressSettingService.selectCodeDetail(FD_ID));
		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/searchJunsuInprogressSuppress",method = RequestMethod.POST)
	public JSONObject seachJunsuInprogressSuppress(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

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

		// 예외요청현황 조회
		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
		String searchName = ObjectUtils.toString(params.get("searchName")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchName")).trim();
		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();
		String searchExceptionStatus = ObjectUtils.toString(params.get("searchExceptionStatus")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchExceptionStatus")).trim();

		String sdate = ObjectUtils.toString(params.get("sdate")).trim();
		String edate = ObjectUtils.toString(params.get("edate")).trim();
		if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
			dbObjParams.put("sdate", sdate + " 00:00:00");
			dbObjParams.put("edate", edate + " 23:59:59");
		}
		else
		{
			Date d = new Date();
			dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
			dbObjParams.put("edate", getNowTimeStamp(d));
		}

		if( "-".equals(searchLevel))
		{
			searchLevel = null;
		}

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		dbObjParams.put("FD_ANALYSISIID", searchFortifyID);
		dbObjParams.put("NAME", searchName);
		dbObjParams.put("FD_LEVEL", searchLevel);
		dbObjParams.put("CATEGORY", searchCategory);
		dbObjParams.put("FD_FPATH", searchFilePath);
		dbObjParams.put("FD_DOMAIN", searchDomain);
		dbObjParams.put("FD_DIVISION", searchDivision);
		dbObjParams.put("FS_EXCEPTION_STATUS", searchExceptionStatus);

		ArrayList<HashMap<String, Object>> selectFprDetail = new ArrayList<>();

		int totCnt = 0;
		if(userLevel.equals("0")){
			return null;
		}
		if(userLevel.equals("2")) {
			dbObjParams.put("U_ID",UID);
			selectFprDetail = analysisSuppressSettingService.selectJunsuInprogressLeaderSuppressList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectJunsuInprogressLeaderSuppressCnt(dbObjParams);
		}else if(userLevel.equals("1")) {
			selectFprDetail = analysisSuppressSettingService.selectJunsuInprogressAdminSuppressList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectJunsuInprogressAdminSuppressCnt(dbObjParams);
		}else if(userLevel.equals("0")) { // 필요한경우 추후 구현
			selectFprDetail = new ArrayList<>();
			totCnt = 0;
		}

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",selectFprDetail);

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value = "/AnalysisSuppressSetting/Exception/Junsu/Reject",method = RequestMethod.POST)
	public JSONObject ExceptionJunsuReject(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {

		if(!CommonUtils.isAuthorizedUser(req)) return null;

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		String B_BUILDTYPE = "0"; // 전수분석 x

		String REJECT_REASON = ObjectUtils.toString(params.get("REJECT_REASON")).trim();
		if(StringUtils.isEmpty(REJECT_REASON)){ return null; }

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
			logger.error(e.getMessage());
		}

		if(dataList.size() == 0){ return null; }
		Collections.sort(dataList);

		HashMap<String, Object> dbObjParams = new HashMap<>();

		dbObjParams.put("dataList", dataList);
		dbObjParams.put("APPROVAL_USER", UID);
		dbObjParams.put("EXCEPTION_STATUS", "20");
		dbObjParams.put("APPROVAL_RESULT", "20");
		dbObjParams.put("REJECT_REASON", REJECT_REASON);

		analysisSuppressSettingService.updateJunsuExceptionProcess(dbObjParams);

		JSONObject jObj = new JSONObject();

		// 결재 로그 생성
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();

		dataList.forEach( FD_ID -> {

			dbHistoryParams.clear();
			dbHistoryParams.put("FD_ID", FD_ID);
			dbHistoryParams.put("APPROVAL_STATUS", "20");
			dbHistoryParams.put("APPROVAL_USER", UID);
			dbHistoryParams.put("REQUEST_REASON", "");
			dbHistoryParams.put("REJECT_REASON", REJECT_REASON);

			analysisSuppressSettingService.insertJunsuFprSuppressHistory(dbHistoryParams);
		});

		jObj.put("result", "success");

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/selectJunsuResultDetail",method = RequestMethod.POST)
	public JSONObject selectJunsuResultDetail(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			jObj.put("msg","세선이 만료됬거나 비정상적 접근입니다. 다시 로그인 해주십시오.");
			return jObj;
		}

		String FD_ID = ObjectUtils.toString(params.get("IDX")).trim();

		jObj.put("result",analysisSuppressSettingService.selectJunsuResultDetail(FD_ID));
		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/selectJunsuCodeDetail",method = RequestMethod.POST)
	public JSONObject selectJunsuCodeDetail(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			jObj.put("msg","세선이 만료됬거나 비정상적 접근입니다. 다시 로그인 해주십시오.");
			return jObj;
		}

		String FD_ID = ObjectUtils.toString(params.get("IDX")).trim();

		jObj.put("code",analysisSuppressSettingService.selectJunsuCodeDetail(FD_ID));
		return jObj;

	}

	@ResponseBody
	@RequestMapping("/AnalysisSuppressSetting/JunsuSuppress")
	public JSONObject analysisSuppressSettingJunsuSuppress(HttpServletRequest req, @RequestParam HashMap<String, Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 세션로그인 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false) {
			jObj.put("msg","Invaild Request");
			return jObj;
		}

		// 데이터 Parsing
		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();
		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}
		ArrayList<String> dataList = new ArrayList<String>(jDataArr);
		if(dataList.size() == 0){ return null; }
		Collections.sort(dataList);

		// DB접근객체 생성
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.put("dataList", dataList);

		ArrayList<HashMap<String, Object>> selectFprDetailSuppress = analysisSuppressSettingService.selectJunsuFprDetailSuppress(dbObjParams);
		jObj.put("result", selectFprDetailSuppress);

		// 예외 사유 리스트
		List<HashMap<String,Object>> suppressReasonList = configureService.selectSuppressReason();
		jObj.put("suppressReasonList",suppressReasonList);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/JunsuSuppressSubmit",method = RequestMethod.POST)
	public JSONObject JunsuSuppressSubmit(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 세션로그인 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false) {
			jObj.put("msg","Invaild Request");
			return jObj;
		}

		// 세션 U_ID 조회
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		// 데이터 Parsing
		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();
		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}
		ArrayList<HashMap<String, Object>> dataList = new ArrayList<HashMap<String, Object>>(jDataArr);
		if(dataList.size() == 0){ return null; }

		// DB접근객체 생성
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		for(HashMap<String,Object> dataListMap : dataList){
			// 정보 조회
			String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
			String FL_ID = analysisSuppressSettingService.getJunsuFlIdByFdId(FD_ID);
			String B_ID = analysisResultsDetailService.getJunsuBuildBID(FL_ID);

			// TB_FPRDETAIL 취약점 예외처리 내용 수정
			dbObjParams.clear();
			dbObjParams.put("FL_ID",FL_ID);
			dbObjParams.put("FD_ID",FD_ID);
			if(ObjectUtils.toString(dataListMap.get("FD_IS_SUPPRESS")).equals("Y")){
				dbObjParams.put("FD_SUPPRESS", "1");
				dbObjParams.put("FD_SUPPRESS_COMMENTS", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
				dbObjParams.put("FD_SUPPRESS_REGDATE", CommonUtils.getNowTimeStamp());
				dbObjParams.put("FD_ANALYSISIID", analysisResultsDetailService.selectJunsuFprDetailIIDSuppress(FD_ID));
			} else {
				dbObjParams.put("FD_SUPPRESS", "0");
				dbObjParams.put("FD_SUPPRESS_COMMENTS", "");
				dbObjParams.put("FD_SUPPRESS_REGDATE", "");
			}
			analysisResultsDetailService.updateJunsuFprDetailSuppress(dbObjParams);

			//	각 B_ID에 엮여있는 TB_FPRDETAIL의 IID값들에 대해 모두 취약점 동기
			String FD_ANALYSISIID = analysisResultsDetailService.selectJunsuFprDetailIIDSuppress(FD_ID);
			dbObjParams.put("FD_ANALYSISIID", FD_ANALYSISIID);
			dbObjParams.put("B_ID", B_ID);
			analysisResultsDetailService.updateJunsuFprDetailSuppressAll(dbObjParams);

			// SELECT TB_FPRSUPPRESS
			HashMap<String, Object> suppressMap = analysisResultsDetailService.selectJunsuFprSuppress(dbObjParams);

			if(ObjectUtils.toString(dataListMap.get("FD_IS_SUPPRESS")).equals("Y")){

				if( suppressMap != null)
				{
					dbObjParams.put("EXCEPTION_STATUS", "40");
					analysisResultsDetailService.updateJunsuExceptionReason(dbObjParams);

					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_STATUS", "10");
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertJunsuFprSuppressHistory(dbObjParams);
				}
				else
				{
					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REQUEST_USER", UID);
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("EXCEPTION_STATUS", "40");
					dbObjParams.put("APPROVAL_RESULT", "10");

					analysisResultsDetailService.insertJunsuFprSuppress(dbObjParams);


					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_STATUS", "10");
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertJunsuFprSuppressHistory(dbObjParams);
				}



			}
			else
			{
				if( suppressMap != null)
				{
					dbObjParams.put("EXCEPTION_STATUS", "50");
					analysisResultsDetailService.updateJunsuExceptionReason(dbObjParams);

					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_STATUS", "50");
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertJunsuFprSuppressHistory(dbObjParams);
				}
				else
				{
					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REQUEST_USER", UID);
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("EXCEPTION_STATUS", "50");
					dbObjParams.put("APPROVAL_RESULT", "10");

					analysisResultsDetailService.insertJunsuFprSuppress(dbObjParams);


					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_STATUS", "50");
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertJunsuFprSuppressHistory(dbObjParams);
				}
			}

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
			dbObjParams.put("FL_CRITICALCNT", CriticalCnt);
			dbObjParams.put("FL_HIGHCNT", HighCnt);
			dbObjParams.put("FL_MEDIUMCNT", MediumCnt);
			dbObjParams.put("FL_LOWCNT", LowCnt);
			analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);

			if(CriticalCnt == 0 && HighCnt == 0 && MediumCnt == 0 && LowCnt == 0){
				//	가장 최근의 FL_ID의 Critical, High, Medium, Low = 0 일 경우 해당 B_BID 는 더 이상 사용 불가능
				dbObjParams.clear();
				dbObjParams.put("B_USEYN", "N");
				dbObjParams.put("FL_ID", FL_ID);
				analysisResultsDetailService.updateJunsuBuildUseYN(dbObjParams);
			} else {
				//	사용 가능으로 변경
				dbObjParams.clear();
				dbObjParams.put("B_USEYN", "Y");
				dbObjParams.put("FL_ID", FL_ID);
				analysisResultsDetailService.updateJunsuBuildUseYN(dbObjParams);
			}

		}// end For

		return jObj;
	}


	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/createJunsuAdminComment",method = RequestMethod.POST)
	public JSONObject createJunsuAdminComment(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			jObj.put("msg","세선이 만료됬거나 비정상적 접근입니다. 다시 로그인 해주십시오.");
			return jObj;
		}

		// 관리자 검증
		HttpSession session = req.getSession();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		if(userLevel.equals("0")){
			jObj.put("msg","관리자 혹은 책임자만 접근가능한 권한입니다.");
			return jObj;
		}

		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
		if(dataStr.isEmpty()){
			jObj.put("msg","데이터는 필수정보입니다.");
			return jObj;
		}
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		if(UID.isEmpty()){
			jObj.put("msg","로그인정보를 확인해주십시오.");
			return jObj;
		}

		// 데이터처리
		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();

		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}

		ArrayList<HashMap<String, Object>> dataList = new ArrayList<HashMap<String, Object>>(jDataArr);
		if(dataList.size() == 0){
			jObj.put("msg","JSON데이터 파싱 오류");
			return jObj;
		}

		String B_BUILDTYPE = "1";

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();

		// ADMIN_COMMENT INSERT
		if(B_BUILDTYPE.equals("0")){
			for(HashMap<String,Object> dataListMap : dataList){

				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				String ADMIN_COMMENT = ObjectUtils.toString(dataListMap.get("ADMIN_COMMENT")).trim();
				String FL_ID = analysisSuppressSettingService.getFlIdByFdId(FD_ID);

				dbObjParams.clear();
				dbObjParams.put("FL_ID", FL_ID);
				dbObjParams.put("FD_ID", FD_ID);
				dbObjParams.put("FD_ADMIN_COMMENT", ADMIN_COMMENT);
				analysisResultsDetailService.updateComments(dbObjParams);

				// 결제 로그 생성
				dbHistoryParams.clear();
				dbHistoryParams.put("FL_ID", FL_ID);
				dbHistoryParams.put("FD_ID", FD_ID);
				dbHistoryParams.put("APPROVAL_STATUS", "10");
				dbHistoryParams.put("APPROVAL_USER", UID);
				dbHistoryParams.put("REQUEST_REASON", "");
				dbHistoryParams.put("REJECT_REASON", "");
				analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);

				// 결제 로그 업데이트
				String S_ID = analysisResultsDetailService.getSID(dbObjParams);
				dbObjParams.put("S_ID",S_ID);
				analysisResultsDetailService.updateCommentsHistory(dbObjParams);

			} // End For
		}// End If

		if(B_BUILDTYPE.equals("1")){
			for(HashMap<String,Object> dataListMap : dataList){

				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				String ADMIN_COMMENT = ObjectUtils.toString(dataListMap.get("ADMIN_COMMENT")).trim();
				String FL_ID = analysisSuppressSettingService.getJunsuFlIdByFdId(FD_ID);

				dbObjParams.clear();
				dbObjParams.put("J_FL_ID", FL_ID);
				dbObjParams.put("J_FD_ID", FD_ID);
				dbObjParams.put("FD_ADMIN_COMMENT", ADMIN_COMMENT);
				analysisResultsDetailService.updateJunsuComments(dbObjParams);

				// 결제 로그 생성
				dbHistoryParams.clear();
				dbHistoryParams.put("FL_ID", FL_ID);
				dbHistoryParams.put("FD_ID", FD_ID);
				dbHistoryParams.put("APPROVAL_STATUS", "10");
				dbHistoryParams.put("APPROVAL_USER", UID);
				dbHistoryParams.put("REQUEST_REASON", "");
				dbHistoryParams.put("REJECT_REASON", "");
				analysisResultsDetailService.insertJunsuFprSuppressHistory(dbHistoryParams);

				// 결제 로그 업데이트
				String S_ID = analysisResultsDetailService.getJunsuSID(dbObjParams);
				dbObjParams.put("S_ID",S_ID);
				analysisResultsDetailService.updateJunsuCommentsHistory(dbObjParams);

			} // End For
		}// End If



		// 리턴
		jObj.put("msg","success");

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/Exception/Junsu/Approval",method = RequestMethod.POST)
	public JSONObject JunsuExceptionApproval(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 세션 로그인 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false) { return null; }

		// 세션 UID 조회
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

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
			logger.error(e.getMessage());
		}

		if(dataList.size() == 0){ return null; }
		Collections.sort(dataList);

		// DB접근 객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<String,Object>();
		dbObjParams.clear();

		// 데이터 INSERT
		dbObjParams.put("APPROVAL_USER", UID);
		dbObjParams.put("EXCEPTION_STATUS", "20");
		dbObjParams.put("APPROVAL_RESULT", "10");
		dbObjParams.put("dataList", dataList);

		analysisSuppressSettingService.updateJunsuExceptionProcess(dbObjParams);

		jObj.put("result","success");

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSelf/searchJunsuSuppressSelf",method = RequestMethod.POST)
	public JSONObject searchJunsuSuppressSelf(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return null;
		}

		// 리턴 객체 생성
		JSONObject jObj = new JSONObject();

		// DB접근 객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<>();

//		// 페이징처리 start
//		int indexStart = 1;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
//			indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
//			indexStart++;
//		}
//		dbObjParams.put("firstIndex",indexStart);
//
//		int indexEnd = 10;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
//			indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
//			indexEnd = indexStart + ( indexEnd - 1 );
//		}
//		dbObjParams.put("lastIndex",indexEnd);
//
//		int draw = 1;
//		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
//			draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
//		}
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

		// 예외요청현황 조회
		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
		String searchName = ObjectUtils.toString(params.get("searchName")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchName")).trim();
		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();

		String sdate = ObjectUtils.toString(params.get("sdate")).trim();
		String edate = ObjectUtils.toString(params.get("edate")).trim();
		if( !StringUtils.isEmpty(sdate) && !StringUtils.isEmpty(edate)){
			dbObjParams.put("sdate", sdate + " 00:00:00");
			dbObjParams.put("edate", edate + " 23:59:59");
		}
		else
		{
			Date d = new Date();
			dbObjParams.put("sdate", getPreviousMonthTimeStamp(d));
			dbObjParams.put("edate", getNowTimeStamp(d));
		}

		if( "-".equals(searchLevel))
		{
			searchLevel = null;
		}

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		dbObjParams.put("FD_ANALYSISIID", searchFortifyID);
		dbObjParams.put("NAME", searchName);
		dbObjParams.put("FD_LEVEL", searchLevel);
		dbObjParams.put("CATEGORY", searchCategory);
		dbObjParams.put("FD_FPATH", searchFilePath);
		dbObjParams.put("FD_DOMAIN", searchDomain);
		dbObjParams.put("FD_DIVISION", searchDivision);

		ArrayList<HashMap<String, Object>> selectFprDetail = new ArrayList<>();

		int totCnt = 0;

		// 책임자 = 본인 요청처리현황 (본인이 처리한현황x)
		if(userLevel.equals("2")) {
			dbObjParams.put("U_ID", UID);
			selectFprDetail = analysisSuppressSettingService.selectJunsuTeamSuppressSelfList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectJunsuTeamSuppressSelfCnt(dbObjParams);

		}
		// 관리자 = 모든 예외처리현황
		if(userLevel.equals("1")) {
			selectFprDetail = analysisSuppressSettingService.selectJunsuLeaderSuppressSelfList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectJunsuLeaderSuppressSelfCnt(dbObjParams);
		}
		// 사용자 = 본인 요청처리현황
		if(userLevel.equals("0")){
			dbObjParams.put("U_ID", UID);
			selectFprDetail = analysisSuppressSettingService.selectJunsuLeaderSuppressSelfList(dbObjParams);
			totCnt = analysisSuppressSettingService.selectJunsuLeaderSuppressSelfCnt(dbObjParams);
		}

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",selectFprDetail);

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/showDetailHistory")
	public JSONObject showDetailHistory(HttpServletRequest req,@RequestParam HashMap<String,Object> params){


		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return null;
		}

		// 리턴 객체 생성
		JSONObject jObj = new JSONObject();

		String FD_ID = ObjectUtils.toString(params.get("FD_ID")).trim();

		List<HashMap<String,Object>> history = analysisSuppressSettingService.selectSuppressHistory(FD_ID);

		jObj.put("history",history);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/showJunsuDetailHistory")
	public JSONObject showJunsuDetailHistory(HttpServletRequest req,@RequestParam HashMap<String,Object> params){


		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return null;
		}

		// 리턴 객체 생성
		JSONObject jObj = new JSONObject();

		String FD_ID = ObjectUtils.toString(params.get("FD_ID")).trim();

		List<HashMap<String,Object>> history = analysisSuppressSettingService.selectJunsuSuppressHistory(FD_ID);

		jObj.put("history",history);

		return jObj;

	}

	@ResponseBody
	@RequestMapping("/AnalysisSuppressSetting/Suppress")
	public JSONObject analysisSuppressSettingSuppress(HttpServletRequest req, @RequestParam HashMap<String, Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 세션로그인 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false) {
			jObj.put("msg","Invaild Request");
			return jObj;
		}

		// 데이터 Parsing
		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();
		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}
		ArrayList<String> dataList = new ArrayList<String>(jDataArr);
		if(dataList.size() == 0){ return null; }
		Collections.sort(dataList);

		// DB접근객체 생성
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.put("dataList", dataList);

		ArrayList<HashMap<String, Object>> selectFprDetailSuppress = analysisSuppressSettingService.selectFprDetailSuppress(dbObjParams);
		jObj.put("result", selectFprDetailSuppress);

		// 예외 사유 리스트
		List<HashMap<String,Object>> suppressReasonList = configureService.selectSuppressReason();
		jObj.put("suppressReasonList",suppressReasonList);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/SuppressSubmit",method = RequestMethod.POST)
	public JSONObject SuppressSubmit(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 세션로그인 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false) {
			jObj.put("msg","Invaild Request");
			return jObj;
		}

		// 세션 U_ID 조회
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		// 데이터 Parsing
		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();
		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}
		ArrayList<HashMap<String, Object>> dataList = new ArrayList<HashMap<String, Object>>(jDataArr);
		if(dataList.size() == 0){ return null; }

		// DB접근객체 생성
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		for(HashMap<String,Object> dataListMap : dataList){
			// 정보 조회
			String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
			String FL_ID = analysisSuppressSettingService.getFlIdByFdId(FD_ID);
			String B_ID = analysisSuppressSettingService.getBIdByFlId(FL_ID);

			// TB_FPRDETAIL 취약점 예외처리 내용 수정
			dbObjParams.clear();
			dbObjParams.put("FL_ID",FL_ID);
			dbObjParams.put("FD_ID",FD_ID);
			if(ObjectUtils.toString(dataListMap.get("FD_IS_SUPPRESS")).equals("Y")){
				dbObjParams.put("FD_SUPPRESS", "1");
				dbObjParams.put("FD_SUPPRESS_COMMENTS", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
				dbObjParams.put("FD_SUPPRESS_REGDATE", CommonUtils.getNowTimeStamp());
				dbObjParams.put("FD_ANALYSISIID", analysisResultsDetailService.selectFprDetailIIDSuppress(FD_ID));
			} else {
				dbObjParams.put("FD_SUPPRESS", "0");
				dbObjParams.put("FD_SUPPRESS_COMMENTS", "");
				dbObjParams.put("FD_SUPPRESS_REGDATE", "");
			}
			analysisResultsDetailService.updateFprDetailSuppress(dbObjParams);

			//	각 B_ID에 엮여있는 TB_FPRDETAIL의 IID값들에 대해 모두 취약점 동기
			String FD_ANALYSISIID = analysisResultsDetailService.selectFprDetailIIDSuppress(FD_ID);
			dbObjParams.put("FD_ANALYSISIID", FD_ANALYSISIID);
			dbObjParams.put("B_ID", B_ID);
			analysisResultsDetailService.updateFprDetailSuppressAll(dbObjParams);

			// SELECT TB_FPRSUPPRESS
			HashMap<String, Object> suppressMap = analysisResultsDetailService.selectFprSuppress(dbObjParams);

			if(ObjectUtils.toString(dataListMap.get("FD_IS_SUPPRESS")).equals("Y")){

				if( suppressMap != null)
				{
					dbObjParams.put("EXCEPTION_STATUS", "40");
					analysisResultsDetailService.updateExceptionReason(dbObjParams);

					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_STATUS", "10");
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertFprSuppressHistory(dbObjParams);
				}
				else
				{
					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REQUEST_USER", UID);
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("EXCEPTION_STATUS", "40");
					dbObjParams.put("APPROVAL_RESULT", "10");

					analysisResultsDetailService.insertFprSuppress(dbObjParams);


					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_STATUS", "10");
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertFprSuppressHistory(dbObjParams);
				}



			}
			else
			{
				if( suppressMap != null)
				{
					dbObjParams.put("EXCEPTION_STATUS", "50");
					analysisResultsDetailService.updateExceptionReason(dbObjParams);

					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_STATUS", "50");
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertFprSuppressHistory(dbObjParams);
				}
				else
				{
					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REQUEST_USER", UID);
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("EXCEPTION_STATUS", "50");
					dbObjParams.put("APPROVAL_RESULT", "10");

					analysisResultsDetailService.insertFprSuppress(dbObjParams);


					dbObjParams.clear();
					dbObjParams.put("FL_ID", FL_ID);
					dbObjParams.put("FD_ID", FD_ID);
					dbObjParams.put("APPROVAL_STATUS", "50");
					dbObjParams.put("APPROVAL_USER", UID);
					dbObjParams.put("REQUEST_REASON", ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim());
					dbObjParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertFprSuppressHistory(dbObjParams);
				}
			}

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
			dbObjParams.put("FL_CRITICALCNT", CriticalCnt);
			dbObjParams.put("FL_HIGHCNT", HighCnt);
			dbObjParams.put("FL_MEDIUMCNT", MediumCnt);
			dbObjParams.put("FL_LOWCNT", LowCnt);
			analysisResultsDetailService.updateLevelCnt(dbObjParams);

			if(CriticalCnt == 0 && HighCnt == 0 && MediumCnt == 0 && LowCnt == 0){
				//	가장 최근의 FL_ID의 Critical, High, Medium, Low = 0 일 경우 해당 B_BID 는 더 이상 사용 불가능
				dbObjParams.clear();
				dbObjParams.put("B_USEYN", "N");
				dbObjParams.put("FL_ID", FL_ID);
				analysisResultsDetailService.updateBuildUseYN(dbObjParams);
			} else {
				//	사용 가능으로 변경
				dbObjParams.clear();
				dbObjParams.put("B_USEYN", "Y");
				dbObjParams.put("FL_ID", FL_ID);
				analysisResultsDetailService.updateBuildUseYN(dbObjParams);
			}

		}// end For

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisSuppressSetting/Exception/Approval",method = RequestMethod.POST)
	public JSONObject ExceptionApproval(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 세션 로그인 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false) { return null; }

		// 세션 UID 조회
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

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
			logger.error(e.getMessage());
		}

		if(dataList.size() == 0){ return null; }
		Collections.sort(dataList);

		// DB접근 객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<String,Object>();
		dbObjParams.clear();

		// 데이터 INSERT
		dbObjParams.put("APPROVAL_USER", UID);
		dbObjParams.put("EXCEPTION_STATUS", "20");
		dbObjParams.put("APPROVAL_RESULT", "10");
		dbObjParams.put("dataList", dataList);

		analysisSuppressSettingService.updateExceptionProcess(dbObjParams);

		jObj.put("result","success");

		return jObj;
	}
}
