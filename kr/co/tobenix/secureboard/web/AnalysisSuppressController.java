package kr.co.tobenix.secureboard.web;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import kr.co.tobenix.secureboard.core.analysis.AnalysisWorkQueue;
import kr.co.tobenix.secureboard.core.fortifySCA.RunProcessSCA;
import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.AccountService;
import kr.co.tobenix.secureboard.service.AnalysisRequestService;
import kr.co.tobenix.secureboard.service.AnalysisSuppressService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import kr.co.tobenix.secureboard.util.CompressionUtil;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.Console;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;


/**
 * @Description	시큐어보드 > 긴급형상분석
 * @author 최배근
 * @since 2020. 11.15
 */
@Controller
public class AnalysisSuppressController {
	
	private final static Logger logger = Logger.getLogger(AnalysisSuppressController.class);
	
	@Resource(name="analysisRequestService")
	private AnalysisRequestService analysisRequestService;

	@Resource(name="accountService")
	private AccountService accountService;



	@Resource(name="analysisSuppressService")
	private AnalysisSuppressService analysisSuppressService;


	
	private String MANAGEMENT_WEBBASEDIR = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_WEBBASEDIR); 
	private String MANAGEMENT_JUNSUBASEDIR = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_JUNSUBASEDIR);




	@RequestMapping(value="/SuppressSync")
	@ResponseBody
	public JSONObject SuppressSync(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
	{

		analysisSuppressService.suppressSyncStart();

		JSONObject jObj = new JSONObject();
		jObj.put("msg", "success");
		return jObj;

	}

	@RequestMapping(value="/SuppressMSG")
	@ResponseBody
	public JSONObject suppressMSG(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
	{

		analysisSuppressService.suppressMSG();

		JSONObject jObj = new JSONObject();
		jObj.put("msg", "success");
		return jObj;

	}

	@RequestMapping(value="/SuppressBatchAnalysis")
	@ResponseBody
	public JSONObject suppressBatchAnalysis(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
	{

		analysisSuppressService.batchAnalysisRequest();

		JSONObject jObj = new JSONObject();
		jObj.put("msg", "success");
		return jObj;

	}

	@ResponseBody
	@RequestMapping(value = "/Suppress/updateConfigure", method = RequestMethod.POST)
	public JSONObject UpdateMSGConfigure(HttpServletRequest req, @RequestParam HashMap<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return null;
		}

		analysisSuppressService.updateMSGConf(param);

		JSONObject jObj = new JSONObject();
		jObj.put("msg", "success");
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/Suppress/updateCsrNoNew", method = RequestMethod.POST)
	public JSONObject UpdateCsrNoNew(HttpServletRequest req, @RequestParam HashMap<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return null;
		}

		analysisSuppressService.updateSuppressNewCSR(param);

		JSONObject jObj = new JSONObject();
		jObj.put("msg", "success");
		return jObj;
	}


	private String getNowTimeStamp(Date d){
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		return ObjectUtils.toString(sdf.format(d));
	}

	private String getPreviousMonthTimeStamp(Date d){
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd 00:00:00");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		cal.add(Calendar.MONTH, -1);
		return ObjectUtils.toString(sdf.format(cal.getTime()));
	}

	@RequestMapping(value="/AnalysisSuppress")
	public String AnalysisResults(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		try
		{

			//	분석결과 검색
			int currentPageNo = 1;
			if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
				currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
			}

			int defaultPageRows = 10;
			if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("defaultPageRows")).trim())){
				try
				{
					defaultPageRows = Integer.parseInt(ObjectUtils.toString(params.get("defaultPageRows")).trim());
				}
				catch (Exception ex)
				{

				}

			}

			PaginationInfo paginationInfo = new PaginationInfo();
			paginationInfo.setCurrentPageNo(currentPageNo);
			paginationInfo.setRecordCountPerPage(defaultPageRows);
			paginationInfo.setPageSize(5);

			dbObjParams.clear();
			//	U_ID
			HttpSession session = req.getSession();
			String ID = ObjectUtils.toString(session.getAttribute("userID")).trim();
			String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


			//	CSRNO
			String searchCSRNO = ObjectUtils.toString(params.get("searchCSRNO")).trim();
			if( !StringUtils.isEmpty(searchCSRNO)){
				dbObjParams.put("searchCSRNO", searchCSRNO);
				model.addAttribute("searchCSRNO", searchCSRNO);
			}

			//	ID
			String searchID = ObjectUtils.toString(params.get("searchID")).trim();
			if( !StringUtils.isEmpty(searchID)){
				dbObjParams.put("searchID", searchID);
				model.addAttribute("searchID", searchID);
			}

			//	사용자이름
			String userName = ObjectUtils.toString(params.get("searchUserName")).trim();
			if( !StringUtils.isEmpty(userName)){
				dbObjParams.put("searchUserName", userName);
				model.addAttribute("searchUserName", userName);
			}

			//	상태
			String searchType = ObjectUtils.toString(params.get("searchType")).trim();
			if( !StringUtils.isEmpty(searchType)){
				dbObjParams.put("searchType", searchType);
				model.addAttribute("searchType", searchType);
			} else {
				model.addAttribute("searchType", "");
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


			// 사용자 ,팀관리자
			if(!userLevel.equals("1")){

				dbObjParams.put("ID", ID);

			}

			int totCnt = analysisSuppressService.selectSuppressListCnt(dbObjParams);
			paginationInfo.setTotalRecordCount(totCnt);
			int cntPerPage = paginationInfo.getRecordCountPerPage();
			int lastIndex = totCnt - (cntPerPage * (currentPageNo - 1));
			int firstIndex = lastIndex - cntPerPage + 1;
			if(firstIndex < 0){firstIndex = 1;}

			dbObjParams.put("firstIndex", ObjectUtils.toString(firstIndex).trim());
			dbObjParams.put("lastIndex", ObjectUtils.toString(lastIndex).trim());

			ArrayList<HashMap<String, Object>> fprList = analysisSuppressService.selectSuppressList(dbObjParams);

			model.addAttribute("defaultPageRows", defaultPageRows);
			model.addAttribute("paginationInfo", paginationInfo);
			model.addAttribute("fprList", fprList);

		}
		catch (Exception ex)
		{
			logger.error(ex.toString());
		}





		String page = CommonUtils.getPage(req, "AnalysisSuppress");
		return page;
	}

	@RequestMapping(value="/AnalysisSuppress/AnalysisRequest")
	@ResponseBody
	public JSONObject AnalysisRequest(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
	{

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		String isSuccess = "success";

		HttpSession session = req.getSession();
		String U_ID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		try
		{
			String SB_ID = ObjectUtils.toString(params.get("SB_ID")).trim();

			Map<String, Object> dbParams = new HashMap<>();
			dbParams.put("SB_ID", SB_ID);

			Map<String, Object> suppressInfo = analysisSuppressService.selectSuppress(dbParams);

			if( suppressInfo != null)
			{
				String DB_CSR_NO = ObjectUtils.toString(suppressInfo.get("CSR_NO"));
				String DB_ID = ObjectUtils.toString(suppressInfo.get("ID"));
				String DB_IS_BUILD = ObjectUtils.toString(suppressInfo.get("IS_BUILD"));

				if( "0".equals(DB_IS_BUILD))
				{
					dbParams.put("CSR_NO", DB_CSR_NO);
					dbParams.put("ID", DB_ID);
					dbParams.put("BUILD_TYPE", "M");

					isSuccess = analysisSuppressService.analysisRequest(dbParams , U_ID);

				}
				else
				{
					// 분석전 상태가 아닌 경우
					isSuccess = "분석 진행 중 입니다.";
				}
			}
			else
			{
				// 긴급형상분석 정보가 없는 경우
				isSuccess = "분석 정보가 없습니다.";
			}
		}
		catch (Exception ex)
		{
			isSuccess = "분석 요청 중 오류가 발생 했습니다.";

			logger.error(ex.toString());
		}

		logger.info("==============> isSuccess : " + isSuccess);

		JSONObject jObj = new JSONObject();

		jObj.put("msg", isSuccess);

		return jObj;

	}

	@RequestMapping(value="/AnalysisSuppress/AnalysisRequestAll")
	@ResponseBody
	public JSONObject AnalysisRequestAll(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
	{

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		String isSuccess = "success";

		HttpSession session = req.getSession();
		String U_ID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		String ID = ObjectUtils.toString(session.getAttribute("userID")).trim();

		try
		{

			Map<String, Object> dbParams = new HashMap<>();

			// 사용자 ,팀관리자
			if(!userLevel.equals("1")){

				dbParams.put("ID", ID);

			}

			List<Map<String, Object>> suppressInfoList = analysisSuppressService.selectSuppressBuildList(dbParams);

			for (int i = 0; i < suppressInfoList.size(); i++) {

				String DB_CSR_NO = ObjectUtils.toString(suppressInfoList.get(i).get("CSR_NO"));
				String DB_ID = ObjectUtils.toString(suppressInfoList.get(i).get("ID"));
				String DB_IS_BUILD = ObjectUtils.toString(suppressInfoList.get(i).get("IS_BUILD"));
				String DB_SB_ID = ObjectUtils.toString(suppressInfoList.get(i).get("SB_ID"));

				logger.info("긴급 일괄 분석 요청 : " + DB_CSR_NO + "/" + DB_ID);

				if( "0".equals(DB_IS_BUILD))
				{
					dbParams.put("CSR_NO", DB_CSR_NO);
					dbParams.put("ID", DB_ID);
					dbParams.put("SB_ID", DB_SB_ID);
					dbParams.put("BUILD_TYPE", "M");

					isSuccess = analysisSuppressService.analysisRequest(dbParams , U_ID);

				}

			}

		}
		catch (Exception ex)
		{
			isSuccess = "분석 요청 중 오류가 발생 했습니다.";

			logger.error(ex.toString());
		}

		logger.info("==============> isSuccess : " + isSuccess);

		JSONObject jObj = new JSONObject();

		jObj.put("msg", isSuccess);

		return jObj;

	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisSuppress/searchSuppress",method = RequestMethod.POST)
	public JSONObject searchSuppress(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if( isAuthorizedUser == false){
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

		// 예외요청현황 상세조회
		HttpSession session = req.getSession();
		String ID = ObjectUtils.toString(session.getAttribute("userID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

		String searchCSRNO = ObjectUtils.toString(params.get("searchCSRNO")).trim();
		if( !StringUtils.isEmpty(searchCSRNO)){
			dbObjParams.put("searchCSRNO", searchCSRNO);
		}

		String searchID = ObjectUtils.toString(params.get("searchID")).trim();
		if( !StringUtils.isEmpty(searchID)){
			dbObjParams.put("searchID", searchID);
		}

		String userName = ObjectUtils.toString(params.get("searchUserName")).trim();
		if( !StringUtils.isEmpty(userName)){
			dbObjParams.put("searchUserName", userName);
		}

		String searchType = ObjectUtils.toString(params.get("searchType")).trim();
		if( !StringUtils.isEmpty(searchType)){
			dbObjParams.put("searchType", searchType);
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

		if(!userLevel.equals("1")){
			dbObjParams.put("ID", ID);
		}



		int totCnt = analysisSuppressService.selectSuppressListCnt(dbObjParams);
		ArrayList<HashMap<String, Object>> fprList = analysisSuppressService.selectSuppressList(dbObjParams);

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",fprList);

		return jObj;

	}
}
