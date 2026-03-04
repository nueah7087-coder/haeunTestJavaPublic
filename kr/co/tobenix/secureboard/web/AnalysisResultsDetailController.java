package kr.co.tobenix.secureboard.web;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.AnalysisResultsDetailService;
import kr.co.tobenix.secureboard.service.ConfigureService;
import kr.co.tobenix.secureboard.service.ProjectManagementsService;
import kr.co.tobenix.secureboard.util.CommonUtils;

import kr.co.tobenix.secureboard.util.CompressionUtil;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.core.JsonParser;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;


/**
 * @Description	시큐어보드 > 분석결과 조회 > 분석결과 상세내역(사용자, 관리자)
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class AnalysisResultsDetailController {
	
	private final static Logger logger = Logger.getLogger(AnalysisResultsDetailController.class);
	
	@Resource(name="analysisResultsDetailService")
	private AnalysisResultsDetailService analysisResultsDetailService;

	@Resource(name = "projectManagementsService")
	private ProjectManagementsService projectManagementsService;

	@Resource(name = "configureService")
	private ConfigureService configureService;
	
	private String returnLEVEL(String _str){
		if(_str.equals("4")){ _str = "Critical"; }
		if(_str.equals("3")){ _str = "High"; }
		if(_str.equals("2")){ _str = "Medium"; }
		if(_str.equals("1")){ _str = "Low"; }
		
		return _str;
	}
	
	@RequestMapping(value="/AnalysisResultsDetail", method=RequestMethod.POST)
	public String AnalysisResultsDetail(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {
		
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }
		
		String FL_ID = ObjectUtils.toString(params.get("idx")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return "redirect:/j_spring_security_logout"; }
		model.addAttribute("FL_ID", FL_ID);
		
		String B_BUILDTYPE = ObjectUtils.toString(params.get("buildType")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return "redirect:/j_spring_security_logout"; }
		model.addAttribute("B_BUILDTYPE", B_BUILDTYPE);

		int defaultPageRows = 10;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("defaultPageRows")).trim())){
			defaultPageRows = Integer.parseInt(ObjectUtils.toString(params.get("defaultPageRows")).trim());
		}

		int currentPageNo = 1;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
			currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
		}

		model.addAttribute("pageIndex", currentPageNo);
				
		// Search Filter
		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();
		String searchExceptionStatus = ObjectUtils.toString(params.get("searchExceptionStatus")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchExceptionStatus")).trim();
		String searchSuppress = ObjectUtils.toString(params.get("searchSuppress")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchSuppress")).trim();


		if( searchLevel != null && "-".equals(searchLevel))
		{
			searchLevel = null;
		}

		if( searchSuppress != null && "-".equals(searchSuppress))
		{
			searchSuppress = null;
		}

		Map<String, String> searchFilter = new HashMap<>();
		searchFilter.put("searchFortifyID", searchFortifyID);
		searchFilter.put("searchLevel", searchLevel);
		searchFilter.put("searchCategory", searchCategory);
		searchFilter.put("searchDomain", searchDomain);
		searchFilter.put("searchDivision", searchDivision);
		searchFilter.put("searchExceptionStatus", searchExceptionStatus);
		searchFilter.put("searchSuppress", searchSuppress);
		searchFilter.put("searchFilePath", searchFilePath);
		
		model.addAttribute("searchFilter", searchFilter);
		
		
		//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
		if(B_BUILDTYPE.equals("1")){
			JunsuAnalysis(FL_ID, defaultPageRows, currentPageNo, req, model, searchFilter);
		} else {
			Analysis(FL_ID, defaultPageRows, currentPageNo, req, model, searchFilter);
		}

		// 현재 사용자가 isSpecial인지 검증
		HttpSession session = req.getSession();
		String U_ID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String isSpecial = analysisResultsDetailService.isSpecialLeader(U_ID);
		model.addAttribute("isSpecial",isSpecial);

		String page = CommonUtils.getPage(req, "AnalysisResultsDetail");
		return page;
	}
	
	public void JunsuAnalysis(String FL_ID, int defaultPageRows, int currentPageNo, HttpServletRequest req, Model model, Map<String, String> searchFilter){
		HttpSession session = req.getSession();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		
		//	분석결과 요약
		HashMap<String, Object> selectSummaryFprList = analysisResultsDetailService.selectSummaryJunsuFprList(FL_ID);
		model.addAttribute("selectSummaryFprList", selectSummaryFprList);

		String shared_yn = selectSummaryFprList.get("SHARED_YN").toString();

		model.addAttribute("shared_yn", shared_yn);


		// 프로젝트 리더 Select
		String projectID = selectSummaryFprList.get("PROJECTID").toString();

		Map<String, Object> dbProParams = new HashMap<>();
		dbProParams.put("projectId", projectID);
		dbProParams.put("role", "leader");

		// 예외 승인자 목록 구성
		// 사용자
		if(userLevel.equals("0")){
			List<Map<String, Object>> projectLeader = projectManagementsService.selectSpecialUsers(dbProParams);

			List<Map<String, Object>> projectAdmin = projectManagementsService.selectAdminUsers(dbProParams);

			projectLeader.addAll(projectAdmin);

			model.addAttribute("projectLeader", projectLeader);
		}
		//	책임자
		else if(userLevel.equals("2")){

			// [광주은행] 책임자는 special leader 를 select
			dbProParams.clear();
			dbProParams.put("projectId",projectID);
			List<Map<String, Object>> projectLeader = projectManagementsService.selectProjectSpecialLeaders(dbProParams);
			model.addAttribute("projectLeader", projectLeader);

		}

		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		//	사용자
		String FD_SUPPRESS = null;
		if(userLevel.equals("0")){ FD_SUPPRESS = "0"; }
		//	관리자
		else if(userLevel.equals("1")){ }
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		
		//  검색필터
		if (searchFilter != null) {
			dbObjParams.put("FD_ANALYSISIID", searchFilter.get("searchFortifyID"));
			dbObjParams.put("FD_LEVEL", searchFilter.get("searchLevel"));
			dbObjParams.put("CATEGORY", searchFilter.get("searchCategory"));
			dbObjParams.put("FD_FPATH", searchFilter.get("searchFilePath"));
			dbObjParams.put("FD_DOMAIN", searchFilter.get("searchDomain"));
			dbObjParams.put("FD_DIVISION", searchFilter.get("searchDivision"));
			dbObjParams.put("FS_EXCEPTION_STATUS", searchFilter.get("searchExceptionStatus"));
			dbObjParams.put("FS_SUPPRESS", searchFilter.get("searchSuppress"));
		}		

		
		ArrayList<HashMap<String, Object>> selectFprDetail = analysisResultsDetailService.selectJunsuFprDetail(dbObjParams);

		model.addAttribute("selectFprDetail", selectFprDetail);
		//	\\분석결과 내역
		
		//	취약점 카운트
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_LEVEL", "4");
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		int CriticalCnt = analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);
		
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_LEVEL", "3");
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		int HighCnt = analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);
		
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_LEVEL", "2");
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		int MediumCnt = analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);
		
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_LEVEL", "1");
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		int LowCnt = analysisResultsDetailService.selectJunsuLevelCnt(dbObjParams);

		model.addAttribute("CriticalCnt", CriticalCnt);
		model.addAttribute("HighCnt", HighCnt);
		model.addAttribute("MediumCnt", MediumCnt);
		model.addAttribute("LowCnt", LowCnt);
	}
	
	public void Analysis(String FL_ID, int defaultPageRows, int currentPageNo, HttpServletRequest req, Model model, Map<String, String> searchFilter){
		HttpSession session = req.getSession();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		
		//	분석결과 요약
		HashMap<String, Object> selectSummaryFprList = analysisResultsDetailService.selectSummaryFprList(FL_ID);
		model.addAttribute("selectSummaryFprList", selectSummaryFprList);

		String shared_yn = selectSummaryFprList.get("SHARED_YN").toString();

		model.addAttribute("shared_yn", shared_yn);


		// 프로젝트 리더 Select
		String projectID = selectSummaryFprList.get("PROJECTID").toString();

		Map<String, Object> dbProParams = new HashMap<>();
		dbProParams.put("projectId", projectID);
		dbProParams.put("role", "leader");

//		if( "Y".equals(shared_yn ))
//		{
//			List<Map<String, Object>> projectLeader = projectManagementsService.selectMemberLeaders(dbProParams);
//
//			model.addAttribute("projectLeader", projectLeader);
//		}
//		else
//		{


//		}

		// 예외 승인자 목록 구성
		// 사용자
		if(userLevel.equals("0")){
//			List<Map<String, Object>> projectLeader = projectManagementsService.selectSpecialUsers(dbProParams);
//
//			List<Map<String, Object>> projectAdmin = projectManagementsService.selectAdminUsers(dbProParams);
//
//			projectLeader.addAll(projectAdmin);

			// [광주은행] 사용자는 해당 프로젝트에서 담당자 역할을 하는 책임자를 select
			dbProParams.clear();
			dbProParams.put("projectId",projectID);
			List<Map<String, Object>> projectLeader = projectManagementsService.selectProjectLeaders(dbProParams);

			model.addAttribute("projectLeader", projectLeader);
		}
		//	책임자
		else if(userLevel.equals("2")){

//			List<Map<String, Object>> projectAdmin = projectManagementsService.selectAdminUsers(dbProParams);

			// [광주은행] 책임자는 special leader 를 select
			dbProParams.clear();
			dbProParams.put("projectId",projectID);
			List<Map<String, Object>> projectLeader = projectManagementsService.selectProjectSpecialLeaders(dbProParams);
			model.addAttribute("projectLeader", projectLeader);

		}

		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		//	사용자
		String FD_SUPPRESS = null;
		if(userLevel.equals("0")){ FD_SUPPRESS = "0"; }
		//	관리자
		else if(userLevel.equals("1")){ }
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		
		//  검색필터
		if (searchFilter != null) {
			dbObjParams.put("FD_ANALYSISIID", searchFilter.get("searchFortifyID"));
			dbObjParams.put("FD_LEVEL", searchFilter.get("searchLevel"));
			dbObjParams.put("CATEGORY", searchFilter.get("searchCategory"));
			dbObjParams.put("FD_FPATH", searchFilter.get("searchFilePath"));
			dbObjParams.put("FD_DOMAIN", searchFilter.get("searchDomain"));
			dbObjParams.put("FD_DIVISION", searchFilter.get("searchDivision"));
			dbObjParams.put("FS_EXCEPTION_STATUS", searchFilter.get("searchExceptionStatus"));
			dbObjParams.put("FS_SUPPRESS", searchFilter.get("searchSuppress"));
		}

				
		ArrayList<HashMap<String, Object>> selectFprDetail = analysisResultsDetailService.selectFprDetail(dbObjParams);

		model.addAttribute("selectFprDetail", selectFprDetail);
		//	\\분석결과 내역
		
		//	취약점 카운트
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);		
		dbObjParams.put("FD_LEVEL", "4");
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		dbObjParams.put("FS_EXCEPTION_STATUS", searchFilter.get("searchExceptionStatus"));
		int CriticalCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);
		
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_LEVEL", "3");
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		dbObjParams.put("FS_EXCEPTION_STATUS", searchFilter.get("searchExceptionStatus"));
		int HighCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);
		
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_LEVEL", "2");
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		dbObjParams.put("FS_EXCEPTION_STATUS", searchFilter.get("searchExceptionStatus"));
		int MediumCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);
		
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_LEVEL", "1");
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);
		dbObjParams.put("FS_EXCEPTION_STATUS", searchFilter.get("searchExceptionStatus"));
		int LowCnt = analysisResultsDetailService.selectLevelCnt(dbObjParams);

		model.addAttribute("CriticalCnt", CriticalCnt);
		model.addAttribute("HighCnt", HighCnt);
		model.addAttribute("MediumCnt", MediumCnt);
		model.addAttribute("LowCnt", LowCnt);
	}
	

	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/Suppress", method=RequestMethod.POST)
	public JSONObject Suppress(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }
		
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return null; }
		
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
		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("dataList", dataList);
		
		JSONObject jObj = new JSONObject();
		//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
		if(B_BUILDTYPE.equals("1")){
			ArrayList<HashMap<String, Object>> selectFprDetailSuppress = analysisResultsDetailService.selectJunsuFprDetailSuppress(dbObjParams);
			jObj.put("result", selectFprDetailSuppress);			
		} else {
			ArrayList<HashMap<String, Object>> selectFprDetailSuppress = analysisResultsDetailService.selectFprDetailSuppress(dbObjParams);
			jObj.put("result", selectFprDetailSuppress);
		}

		// 예외 사유 리스트 추가
		List<HashMap<String,Object>> suppressReasonList = configureService.selectSuppressReason();
		jObj.put("suppressReasonList",suppressReasonList);

		return jObj;
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/Exception/Approval", method=RequestMethod.POST)
	public JSONObject ExceptionApproval(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }
		
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }

		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){
			B_BUILDTYPE = "0";
		}
		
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
		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("APPROVAL_USER", UID);
		dbObjParams.put("EXCEPTION_STATUS", "20");
		dbObjParams.put("APPROVAL_RESULT", "10");
		dbObjParams.put("dataList", dataList);
		
		JSONObject jObj = new JSONObject();

		if( "1".equals(B_BUILDTYPE))
		{
			analysisResultsDetailService.updateJunsuExceptionProcess(dbObjParams);
		}
		else
		{
			analysisResultsDetailService.updateExceptionProcess(dbObjParams);
		}



//		// 결재 로그 생성
//		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();
//
//		for(String fdID : dataList){
//
//			dbHistoryParams.clear();
//			dbHistoryParams.put("FL_ID", FL_ID);
//			dbHistoryParams.put("FD_ID", fdID);
//			dbHistoryParams.put("APPROVAL_STATUS", "10");
//			dbHistoryParams.put("APPROVAL_USER", UID);
//			dbHistoryParams.put("REQUEST_REASON", "");
//			dbHistoryParams.put("REJECT_REASON", "");
//
//
//			if( "1".equals(B_BUILDTYPE))
//			{
//				analysisResultsDetailService.insertJunsuFprSuppressHistory(dbHistoryParams);
//			}
//			else
//			{
//				analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);
//			}
//
//
//
//		}


		jObj.put("result", "success");			
		
		return jObj;
	}	
	
	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/Exception/Reject", method=RequestMethod.POST)
	public JSONObject ExceptionReject(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }
		
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }

		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){
			B_BUILDTYPE = "0";
		}

		// 19.06.11
		// 반려 사유 추가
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
		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("APPROVAL_USER", UID);
		dbObjParams.put("EXCEPTION_STATUS", "20");
		dbObjParams.put("APPROVAL_RESULT", "20");
		dbObjParams.put("dataList", dataList);
		dbObjParams.put("REJECT_REASON", REJECT_REASON);
		
		JSONObject jObj = new JSONObject();


		if( "1".equals( B_BUILDTYPE ))
		{
			analysisResultsDetailService.updateJunsuExceptionProcess(dbObjParams);
		}
		else
		{
			analysisResultsDetailService.updateExceptionProcess(dbObjParams);
		}





		// 결재 로그 생성
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();

		for(String fdID : dataList){

			dbHistoryParams.clear();
			dbHistoryParams.put("FL_ID", FL_ID);
			dbHistoryParams.put("FD_ID", fdID);
			dbHistoryParams.put("APPROVAL_STATUS", "20");
			dbHistoryParams.put("APPROVAL_USER", UID);
			dbHistoryParams.put("REQUEST_REASON", "");
			dbHistoryParams.put("REJECT_REASON", REJECT_REASON);

			if( "1".equals( B_BUILDTYPE ))
			{
				analysisResultsDetailService.insertJunsuFprSuppressHistory(dbHistoryParams);
			}
			else
			{
				analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);
			}



		}



		jObj.put("result", "success");			
		
		return jObj;
	}		
	
	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/SuppressSubmit", method=RequestMethod.POST)
	public JSONObject SuppressSubmit(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }
		
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return null; }
		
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
		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
		if(B_BUILDTYPE.equals("1")){
			String B_ID = analysisResultsDetailService.getJunsuBuildBID(FL_ID);
			for(HashMap<String, Object> dataListMap : dataList){
				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				
				//	TB_FPRDETAIL 취약점 예외처리 내용 수정
				dbObjParams.clear();
				dbObjParams.put("FL_ID", FL_ID);
				dbObjParams.put("FD_ID", FD_ID);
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
				
				//	각 B_ID에 엮여있는 TB_JUNSU_FPRDETAIL의 IID값들에 대해 모두 취약점 동기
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
						dbObjParams.put("APPROVAL_STATUS", "40");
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
						dbObjParams.put("APPROVAL_STATUS", "40");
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
			
		} else {
			String B_ID = analysisResultsDetailService.getBuildBID(FL_ID);
			for(HashMap<String, Object> dataListMap : dataList){
				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();

				//	TB_FPRDETAIL 취약점 예외처리 내용 수정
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
						dbObjParams.put("APPROVAL_STATUS", "40");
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
						dbObjParams.put("APPROVAL_STATUS", "40");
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
		}//	\\else
		
		JSONObject jObj = new JSONObject();
		return jObj;
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/RequestSuppress", method=RequestMethod.POST)
	public JSONObject requestSuppress(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }
		
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return null; }

		String LEADERID = ObjectUtils.toString(params.get("LEADERID")).trim();
		if(StringUtils.isEmpty(LEADERID)){ return null; }
		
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
		
		//	빌드 타입(0:일반, 1:전수, 2:긴급) 분기
		if(B_BUILDTYPE.equals("1")){

			for(HashMap<String, Object> dataListMap : dataList) {
				if (ObjectUtils.toString(dataListMap.get("FD_IS_SUPPRESS")).equals("N"))
					continue;

				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				String requestReason = ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim();

				dbObjParams.clear();
				dbObjParams.put("FL_ID", FL_ID);
				dbObjParams.put("FD_ID", FD_ID);
				dbObjParams.put("REQUEST_REASON", requestReason);
				dbObjParams.put("REQUEST_USER", UID);
				dbObjParams.put("APPROVAL_USER", LEADERID);
				dbObjParams.put("EXCEPTION_STATUS", "10");
				dbObjParams.put("APPROVAL_RESULT", "00");

				int supressCnt = analysisResultsDetailService.selectJunsuFprSupressCnt(dbObjParams);

				if( supressCnt > 0)
				{

					dbObjParams.put("EXCEPTION_STATUS", "30");

					analysisResultsDetailService.updateJunsuFprSupress(dbObjParams);

					// 결재 로그 남긴다.
					dbHistoryParams.clear();
					dbHistoryParams.put("FL_ID", FL_ID);
					dbHistoryParams.put("FD_ID", FD_ID);
					dbHistoryParams.put("APPROVAL_STATUS", "30");
					dbHistoryParams.put("APPROVAL_USER", UID);
					dbHistoryParams.put("REQUEST_REASON", requestReason);
					dbHistoryParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertJunsuFprSuppressHistory(dbHistoryParams);
				}
				else
				{
					analysisResultsDetailService.insertJunsuFprSuppress(dbObjParams);

					// 결재 로그 남긴다.
					dbHistoryParams.clear();
					dbHistoryParams.put("FL_ID", FL_ID);
					dbHistoryParams.put("FD_ID", FD_ID);
					dbHistoryParams.put("APPROVAL_STATUS", "00");
					dbHistoryParams.put("APPROVAL_USER", UID);
					dbHistoryParams.put("REQUEST_REASON", requestReason);
					dbHistoryParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertJunsuFprSuppressHistory(dbHistoryParams);
				}




			}
			
		} else {
			for(HashMap<String, Object> dataListMap : dataList) {
				if (ObjectUtils.toString(dataListMap.get("FD_IS_SUPPRESS")).equals("N"))
					continue;
				
				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				String requestReason = ObjectUtils.toString(dataListMap.get("FD_SUPPRESS_COMMENTS")).trim();
				
				dbObjParams.clear();
				dbObjParams.put("FL_ID", FL_ID);
				dbObjParams.put("FD_ID", FD_ID);
				dbObjParams.put("REQUEST_REASON", requestReason);
				dbObjParams.put("REQUEST_USER", UID);
				dbObjParams.put("APPROVAL_USER", LEADERID);
				dbObjParams.put("EXCEPTION_STATUS", "10");
				dbObjParams.put("APPROVAL_RESULT", "00");

				int supressCnt = analysisResultsDetailService.selectFprSupressCnt(dbObjParams);

				if( supressCnt > 0)
				{
					dbObjParams.put("EXCEPTION_STATUS", "30");

					analysisResultsDetailService.updateFprSupress(dbObjParams);

					// 결재 로그 남긴다.
					dbHistoryParams.clear();
					dbHistoryParams.put("FL_ID", FL_ID);
					dbHistoryParams.put("FD_ID", FD_ID);
					dbHistoryParams.put("APPROVAL_STATUS", "30");
					dbHistoryParams.put("APPROVAL_USER", UID);
					dbHistoryParams.put("REQUEST_REASON", requestReason);
					dbHistoryParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);
				}
				else
				{
					analysisResultsDetailService.insertFprSuppress(dbObjParams);

					// 결재 로그 남긴다.
					dbHistoryParams.clear();
					dbHistoryParams.put("FL_ID", FL_ID);
					dbHistoryParams.put("FD_ID", FD_ID);
					dbHistoryParams.put("APPROVAL_STATUS", "00");
					dbHistoryParams.put("APPROVAL_USER", UID);
					dbHistoryParams.put("REQUEST_REASON", requestReason);
					dbHistoryParams.put("REJECT_REASON", "");

					analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);
				}




			}
		}

		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/RequestSuppressCancel", method=RequestMethod.POST)
	public JSONObject requestSuppressCancel(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }

		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return null; }

		String FD_ID = ObjectUtils.toString(params.get("FD_ID")).trim();
		if(StringUtils.isEmpty(FD_ID)){ return null; }

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();


		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();


		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_ID", FD_ID);
		dbObjParams.put("EXCEPTION_STATUS", "60");
		dbObjParams.put("APPROVAL_RESULT", "30");

		dbHistoryParams.clear();
		dbHistoryParams.put("FL_ID", FL_ID);
		dbHistoryParams.put("FD_ID", FD_ID);
		dbHistoryParams.put("APPROVAL_STATUS", "60");
		dbHistoryParams.put("APPROVAL_USER", UID);
		dbHistoryParams.put("REQUEST_REASON", "");
		dbHistoryParams.put("REJECT_REASON", "");

		//	빌드 타입(0:일반, 1:전수, 2:긴급) 분기
		if(B_BUILDTYPE.equals("1")) {

			analysisResultsDetailService.updateJunsuFprSupressCancel(dbObjParams);

			// 결재 로그 남긴다.
			analysisResultsDetailService.insertJunsuFprSuppressHistory(dbHistoryParams);


		}
		else {

			analysisResultsDetailService.updateFprSupressCancel(dbObjParams);

			analysisResultsDetailService.insertFprSuppressHistory(dbHistoryParams);
		}


		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@RequestMapping(value="/AnalysisResultsDetail/FprDownload", method=RequestMethod.POST)
	public void FprDownload(
			HttpServletRequest req
			, HttpServletResponse res
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return;}
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return; }
		
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return; }
		
		File fileName = null;
		//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
		if(B_BUILDTYPE.equals("1")){
			String FL_FPRNAME = analysisResultsDetailService.getJunsuFprFileName(FL_ID);
			fileName = new File(CommonUtils.getDecodeBase64(FL_FPRNAME));
		} else {
			String FL_FPRNAME = analysisResultsDetailService.getFprFileName(FL_ID);
			fileName = new File(CommonUtils.getDecodeBase64(FL_FPRNAME));
		}
		
		if( !StringUtils.isEmpty(ObjectUtils.toString(fileName).trim())){
			if(fileName.exists()){
				res.setHeader("Content-Disposition", "attachment;filename=\""+ fileName.getName() +"\";");
				res.setHeader("Content-Transfer-Encoding", "binary");
				
				OutputStream out = null;
				FileInputStream fis = null;
				try {
					out = res.getOutputStream();
					fis = new FileInputStream(fileName);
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
	}
	
	@RequestMapping(value="/AnalysisResultsDetail/XmlDownload", method=RequestMethod.POST)
	public void XmlDownload(
			HttpServletRequest req
			, HttpServletResponse res
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return;}
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return; }
		
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return; }
		
		File fileName = null;
		//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
		if(B_BUILDTYPE.equals("1")){
			String FL_XMLNAME = analysisResultsDetailService.getJunsuXmlFileName(FL_ID);
			fileName = new File(CommonUtils.getDecodeBase64(FL_XMLNAME));			
		} else {
			String FL_XMLNAME = analysisResultsDetailService.getXmlFileName(FL_ID);
			fileName = new File(CommonUtils.getDecodeBase64(FL_XMLNAME));
		}
		
		if( !StringUtils.isEmpty(ObjectUtils.toString(fileName).trim())){
			if(fileName.exists()){
				res.setHeader("Content-Disposition", "attachment;filename=\""+ fileName.getName() +"\";");
				res.setHeader("Content-Transfer-Encoding", "binary");
				
				OutputStream out = null;
				FileInputStream fis = null;
				try {
					out = res.getOutputStream();
					fis = new FileInputStream(fileName);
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
	}
	
	@RequestMapping(value="/AnalysisResultsDetail/PdfDownload", method=RequestMethod.POST)
	public void PdfDownload(
			HttpServletRequest req
			, HttpServletResponse res
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return;}
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return; }
		
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return; }
		
		File fileName = null;
		//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
		if(B_BUILDTYPE.equals("1")){
			String FL_PDFNAME = analysisResultsDetailService.getJunsuPdfFileName(FL_ID);
			fileName = new File(CommonUtils.getDecodeBase64(FL_PDFNAME));			
		} else {
			String FL_PDFNAME = analysisResultsDetailService.getPdfFileName(FL_ID);
			fileName = new File(CommonUtils.getDecodeBase64(FL_PDFNAME));
		}
		
		if( !StringUtils.isEmpty(ObjectUtils.toString(fileName).trim())){
			if(fileName.exists()){
				res.setHeader("Content-Disposition", "attachment;filename=\""+ fileName.getName() +"\";");
				res.setHeader("Content-Transfer-Encoding", "binary");
				
				OutputStream out = null;
				FileInputStream fis = null;
				try {
					out = res.getOutputStream();
					fis = new FileInputStream(fileName);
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
	}
	
	@RequestMapping(value="/AnalysisResultsDetail/XlsxDownload", method=RequestMethod.POST)
	public void XlsxDownload(
			HttpServletRequest req
			, HttpServletResponse res
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return;}
		
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return; }
		
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return; }
		
		try {
			File fileName = null;
			//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
			if(B_BUILDTYPE.equals("1")){
				String FL_FPRNAME = analysisResultsDetailService.getJunsuFprFileName(FL_ID);
				File fprFileName = new File(CommonUtils.getDecodeBase64(FL_FPRNAME));
				fileName = new File(fprFileName.getParent(), fprFileName.getName().replaceAll(".fpr", ".xlsx"));
			} else {
				String FL_FPRNAME = analysisResultsDetailService.getFprFileName(FL_ID);
				File fprFileName = new File(CommonUtils.getDecodeBase64(FL_FPRNAME));
				fileName = new File(fprFileName.getParent(), fprFileName.getName().replaceAll(".fpr", ".xlsx"));
			}
			
			//	xlsx 파일 만들고 파일 path 리턴받기
			boolean isMake = isMakeFprDetailXlsx(fileName, B_BUILDTYPE, FL_ID);
			
			if(isMake){
				if( !StringUtils.isEmpty(ObjectUtils.toString(fileName).trim())){
					if(fileName.exists()){
						res.setHeader("Content-Disposition", "attachment;filename=\""+ fileName.getName() +"\";");
						res.setHeader("Content-Transfer-Encoding", "binary");
						
						OutputStream out = null;
						FileInputStream fis = null;
						try {
							out = res.getOutputStream();
							fis = new FileInputStream(fileName);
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
			} else {
				logger.error("Make Detail Xlsx Failed !!");
			}
			
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("/AnalysisResultsDetail/XlsxDownload Service Failed.");		
		}
	}
	
	//	분석결과 상세조회 엑셀 만들기 
	private boolean isMakeFprDetailXlsx(File destFileName, String B_BUILDTYPE, String FL_ID){
		boolean isMake = false;
		
		File dir = new File(destFileName.getParent());
		//	FortifySCA 취약점 회피용 코드
		if(dir.mkdirs()){} else {}
		
		//	데이터 불러오기
		//	취약점 명세 - VulnerabilitySpecification
		int VulnerabilitySpecificationCnt = 0;
		ArrayList<HashMap<String, Object>> VulnerabilitySpecificationList = null;

		//	취약점 리스트 - VulnerabilityList
		int VulnerabilityListCnt = 0;
		ArrayList<HashMap<String, Object>> VulnerabilityList = null; 
		
		//	취약점 예외적용 리스트 - VulnerabilitySuppressList
		int VulnerabilitySuppressCnt = 0;
		ArrayList<HashMap<String, Object>> VulnerabilitySuppressList = null; 
		
		//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
		if(B_BUILDTYPE.equals("1")){
			//	취약점 명세 - VulnerabilitySpecification
			VulnerabilitySpecificationCnt = analysisResultsDetailService.selectJunsuFprDetailXlsxSpecificationCnt(FL_ID);
			VulnerabilitySpecificationList = analysisResultsDetailService.selectJunsuFprDetailXlsxSpecificationList(FL_ID);
			//	취약점 리스트 - VulnerabilityList
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.put("FL_ID", FL_ID);
			dbObjParams.put("FD_SUPPRESS", "0");
			VulnerabilityListCnt = analysisResultsDetailService.selectJunsuFprDetailXlsxListCnt(dbObjParams);
			VulnerabilityList = analysisResultsDetailService.selectJunsuFprDetailXlsxList(dbObjParams);
			//	취약점 예외적용 리스트 - VulnerabilitySuppressList
			dbObjParams.clear();
			dbObjParams.put("FL_ID", FL_ID);
			dbObjParams.put("FD_SUPPRESS", "1");
			VulnerabilitySuppressCnt = analysisResultsDetailService.selectJunsuFprDetailXlsxListCnt(dbObjParams);
			VulnerabilitySuppressList = analysisResultsDetailService.selectJunsuFprDetailXlsxList(dbObjParams);
		} else {
			//	취약점 명세 - VulnerabilitySpecification
			VulnerabilitySpecificationCnt = analysisResultsDetailService.selectFprDetailXlsxSpecificationCnt(FL_ID);
			VulnerabilitySpecificationList = analysisResultsDetailService.selectFprDetailXlsxSpecificationList(FL_ID);
			//	취약점 리스트 - VulnerabilityList
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.put("FL_ID", FL_ID);
			dbObjParams.put("FD_SUPPRESS", "0");
			VulnerabilityListCnt = analysisResultsDetailService.selectFprDetailXlsxListCnt(dbObjParams);
			VulnerabilityList = analysisResultsDetailService.selectFprDetailXlsxList(dbObjParams);
			//	취약점 예외적용 리스트 - VulnerabilitySuppressList
			dbObjParams.clear();
			dbObjParams.put("FL_ID", FL_ID);
			dbObjParams.put("FD_SUPPRESS", "1");
			VulnerabilitySuppressCnt = analysisResultsDetailService.selectFprDetailXlsxListCnt(dbObjParams);
			VulnerabilitySuppressList = analysisResultsDetailService.selectFprDetailXlsxList(dbObjParams);
		}
		//	\\데이터 불러오기
		
		SXSSFWorkbook workbook = new SXSSFWorkbook();

		Font font = workbook.createFont();
		font.setFontHeightInPoints((short)10);

		CellStyle cellStyle = workbook.createCellStyle();
		cellStyle.setWrapText(true);
		cellStyle.setAlignment(CellStyle.ALIGN_LEFT);
		cellStyle.setVerticalAlignment(CellStyle.VERTICAL_CENTER);
		cellStyle.setFont(font);

		Row row = null;
		Cell cell = null;
		

		
		
		//	취약점 리스트 - VulnerabilityList
		SXSSFSheet sheet2 = (SXSSFSheet) workbook.createSheet("취약점 리스트");
		sheet2.setRandomAccessWindowSize(SXSSFWorkbook.DEFAULT_WINDOW_SIZE);
		//	출력 row 생성
		row = sheet2.createRow(1);
		
		//	출력 cell 생성
		row.createCell(1).setCellValue("No.");
		row.createCell(2).setCellValue("취약점 명");
		row.createCell(3).setCellValue("위험도");
		//row.createCell(4).setCellValue("취약점 ID");
		//row.createCell(5).setCellValue("ANALYSIS IID");
		row.createCell(4).setCellValue("파일 명");
		//row.createCell(7).setCellValue("유지/변경");
		//row.createCell(8).setCellValue("도메인");
		row.createCell(5).setCellValue("줄 번호");
		row.createCell(6).setCellValue("소스코드");
		row.createCell(7).setCellValue("결과 요약");
		//row.createCell(12).setCellValue("사용자 ID");
		//row.createCell(13).setCellValue("이름");
		//row.createCell(14).setCellValue("부서");
		row.createCell(8).setCellValue("점검일");
		
		if(VulnerabilityListCnt > 0){
			int i=0, l=0;
			for(HashMap<String, Object> hashMap : VulnerabilityList){
				String CATEGORY = ObjectUtils.toString(hashMap.get("CATEGORY")).trim();
				String FD_LEVEL = returnLEVEL(ObjectUtils.toString(hashMap.get("FD_LEVEL")).trim());
				String B_BUILDID = ObjectUtils.toString(hashMap.get("B_BUILDID")).trim();
				String FD_FPATH = ObjectUtils.toString(hashMap.get("FD_FPATH")).trim();
				String FD_DIVISION = ObjectUtils.toString(hashMap.get("FD_DIVISION")).trim();
				String FD_DOMAIN = ObjectUtils.toString(hashMap.get("FD_DOMAIN")).trim();
				String FD_ANALYSISIID = ObjectUtils.toString(hashMap.get("FD_ANALYSISIID")).trim();
				String FD_LINENO = ObjectUtils.toString(hashMap.get("FD_LINENO")).trim();
				String FD_CODE = ObjectUtils.toString(hashMap.get("FD_CODE")).trim();
				String FD_ABSTRACT = ObjectUtils.toString(hashMap.get("FD_ABSTRACT")).trim();
				String U_ID = ObjectUtils.toString(hashMap.get("U_ID")).trim();
				String U_NAME = ObjectUtils.toString(hashMap.get("U_NAME")).trim();
				String U_TEAM = ObjectUtils.toString(hashMap.get("U_TEAM")).trim();
				String FD_REGDATE = ObjectUtils.toString(hashMap.get("FD_REGDATE")).trim();
				
				String[] CATEGORYArr = returnValueArr(CATEGORY);
				String[] FD_LEVELArr = returnValueArr(FD_LEVEL);
				String[] B_BUILDIDArr = returnValueArr(B_BUILDID);
				String[] FD_FPATHArr = returnValueArr(FD_FPATH);
				String[] FD_DIVISIONArr = returnValueArr(FD_DIVISION);
				String[] FD_DOMAINArr = returnValueArr(FD_DOMAIN);
				String[] FD_ANALYSISIIDArr = returnValueArr(FD_ANALYSISIID);
				String[] FD_LINENOArr = returnValueArr(FD_LINENO);
				String Code = "";
				String[] FD_CODEArr = FD_CODE.split("\n");
				for(int j=0; j<FD_CODEArr.length; j++){
					int LINENO = Integer.parseInt(FD_LINENO) + j - 2;
					Code += (LINENO+":  " + FD_CODEArr[j].trim() +"\n");
				}
				String[] CodeArr = returnValueArr(Code);
				String[] FD_ABSTRACTArr = returnValueArr(FD_ABSTRACT);
				String[] U_IDArr = returnValueArr(U_ID);
				String[] U_NAMEArr = returnValueArr(U_NAME);
				String[] U_TEAMArr = returnValueArr(U_TEAM);
				String[] FD_REGDATEArr = returnValueArr(FD_REGDATE);

				ArrayList<Integer> IntegerList = new ArrayList<Integer>();
				IntegerList.add(CATEGORYArr.length);
				IntegerList.add(FD_LEVELArr.length);
				IntegerList.add(B_BUILDIDArr.length);
				IntegerList.add(FD_FPATHArr.length);
				IntegerList.add(FD_DIVISIONArr.length);
				IntegerList.add(FD_DOMAINArr.length);
				IntegerList.add(FD_ANALYSISIIDArr.length);
				IntegerList.add(FD_LINENOArr.length);
				IntegerList.add(CodeArr.length);
				IntegerList.add(FD_ABSTRACTArr.length);
				IntegerList.add(U_IDArr.length);
				IntegerList.add(U_NAMEArr.length);
				IntegerList.add(U_TEAMArr.length);
				IntegerList.add(FD_REGDATEArr.length);
				
				int maxCount = Collections.max(IntegerList);
				if(maxCount > 1){
					int firstRow = i + 2;
					for(int k=0; k<maxCount ; k++){
						//	출력 row 생성
						row = sheet2.createRow(i+2);
						
						cell = row.createCell(1);
						cell.setCellStyle(cellStyle);
						cell.setCellValue(l+1);
						
						cell = row.createCell(2);
						cell.setCellStyle(cellStyle);
						if(CATEGORYArr.length > k){
							cell.setCellValue(CATEGORYArr[k]);
						} else {
							cell.setCellValue("");
						}
						
						cell = row.createCell(3);
						cell.setCellStyle(cellStyle);
						if(FD_LEVELArr.length > k){
							cell.setCellValue(FD_LEVELArr[k]);
						} else {
							cell.setCellValue("");
						}
						
//						cell = row.createCell(4);
//						cell.setCellStyle(cellStyle);
//						if(B_BUILDIDArr.length > k){
//							cell.setCellValue(B_BUILDIDArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(5);
//						cell.setCellStyle(cellStyle);
//						if(FD_ANALYSISIIDArr.length > k){
//							cell.setCellValue(FD_ANALYSISIIDArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
						
						cell = row.createCell(4);
						cell.setCellStyle(cellStyle);
						if(FD_FPATHArr.length > k){
							cell.setCellValue(FD_FPATHArr[k]);
						} else {
							cell.setCellValue("");
						}
						
//						cell = row.createCell(7);
//						cell.setCellStyle(cellStyle);
//						if(FD_DIVISIONArr.length > k){
//							cell.setCellValue(FD_DIVISIONArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(8);
//						cell.setCellStyle(cellStyle);
//						if(FD_DOMAINArr.length > k){
//							cell.setCellValue(FD_DOMAINArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
						
						cell = row.createCell(5);
						cell.setCellStyle(cellStyle);
						if(FD_LINENOArr.length > k){
							cell.setCellValue(FD_LINENOArr[k]);
						} else {
							cell.setCellValue("");
						}
						
						cell = row.createCell(6);
						cell.setCellStyle(cellStyle);
						if(CodeArr.length > k){
							cell.setCellValue(CodeArr[k]);
						} else {
							cell.setCellValue("");
						}
						
						cell = row.createCell(7);
						cell.setCellStyle(cellStyle);
						if(FD_ABSTRACTArr.length > k){
							cell.setCellValue(FD_ABSTRACTArr[k]);
						} else {
							cell.setCellValue("");
						}
						
//						cell = row.createCell(12);
//						cell.setCellStyle(cellStyle);
//						if(U_IDArr.length > k){
//							cell.setCellValue(U_IDArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(13);
//						cell.setCellStyle(cellStyle);
//						if(U_NAMEArr.length > k){
//							cell.setCellValue(U_NAMEArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(14);
//						cell.setCellStyle(cellStyle);
//						if(U_TEAMArr.length > k){
//							cell.setCellValue(U_TEAMArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
						
						cell = row.createCell(8);
						cell.setCellStyle(cellStyle);
						if(FD_REGDATEArr.length > k){
							cell.setCellValue(FD_REGDATEArr[k]);
						} else {
							cell.setCellValue("");
						}
						
						i++;
					}
					int lastRow = i + 1;
					sheet2.addMergedRegion(new CellRangeAddress(firstRow, lastRow, 1, 1));
				} else {
					//	출력 row 생성
					row = sheet2.createRow(i+2);
					
					cell = row.createCell(1);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(l+1);
					
					cell = row.createCell(2);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(CATEGORY);
					
					cell = row.createCell(3);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(FD_LEVEL);
					
//					cell = row.createCell(4);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(B_BUILDID);
//
//					cell = row.createCell(5);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_ANALYSISIID);
					
					cell = row.createCell(4);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(FD_FPATH);
					
//					cell = row.createCell(7);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_DIVISION);
//
//					cell = row.createCell(8);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_DOMAIN);
					
					cell = row.createCell(5);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(FD_LINENO);
					
					cell = row.createCell(6);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(Code);
					
					cell = row.createCell(7);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(FD_ABSTRACT);
					
//					cell = row.createCell(12);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(U_ID);
//
//					cell = row.createCell(13);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(U_NAME);
//
//					cell = row.createCell(14);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(U_TEAM);
					
					cell = row.createCell(8);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(FD_REGDATE);
					
					i++;
				}
				l++;
			}
		} else {
			//	출력 row 생성
			row = sheet2.createRow(2);
			sheet2.addMergedRegion(new CellRangeAddress(2, 2, 1, 8));
			
			cell = row.createCell(1);
			cell.setCellStyle(cellStyle);
			cell.setCellValue("데이터가 존재하지 않습니다.");
		}
		
		sheet2.setColumnWidth(1, 2000);
		sheet2.setColumnWidth(2, 10000);
		sheet2.setColumnWidth(3, 5000);
//		sheet2.setColumnWidth(4, 9000);
//		sheet2.setColumnWidth(5, 9000);
		sheet2.setColumnWidth(4, 5000);
//		sheet2.setColumnWidth(7, 3000);
//		sheet2.setColumnWidth(8, 5000);
		sheet2.setColumnWidth(5, 2000);
		sheet2.setColumnWidth(6, 15000);
		sheet2.setColumnWidth(7, 15000);
//		sheet2.setColumnWidth(12, 3000);
//		sheet2.setColumnWidth(13, 3000);
//		sheet2.setColumnWidth(14, 7000);
		sheet2.setColumnWidth(8, 7000);
		//	\\취약점 리스트 - VulnerabilityList



		//	취약점 명세 - VulnerabilitySpecification
		SXSSFSheet sheet1 = (SXSSFSheet) workbook.createSheet("조치 가이드");
		sheet1.setRandomAccessWindowSize(SXSSFWorkbook.DEFAULT_WINDOW_SIZE);
		//	출력 row 생성
		row = sheet1.createRow(1);

		//	출력 cell 생성
		row.createCell(1).setCellValue("No.");
		row.createCell(2).setCellValue("취약점 명");
		row.createCell(3).setCellValue("취약점 레벨");
		row.createCell(4).setCellValue("취약점 설명");
		row.createCell(5).setCellValue("해결 가이드");

		if(VulnerabilitySpecificationCnt > 0){
			int i=0, l=0;
			for(HashMap<String, Object> hashMap : VulnerabilitySpecificationList){
				String CATEGORY = ObjectUtils.toString(hashMap.get("CATEGORY")).trim();
				String FD_LEVEL = returnLEVEL(ObjectUtils.toString(hashMap.get("FD_LEVEL")).trim());
				String EXPLANATION = ObjectUtils.toString(hashMap.get("EXPLANATION")).trim();
				String RECOMMEND = ObjectUtils.toString(hashMap.get("RECOMMEND")).trim();

				String[] CATEGORYArr = returnValueArr(CATEGORY);
				String[] FD_LEVELArr = returnValueArr(FD_LEVEL);
				String[] EXPLANATIONArr = returnValueArr(EXPLANATION);
				String[] RECOMMENDArr = returnValueArr(RECOMMEND);

				ArrayList<Integer> IntegerList = new ArrayList<Integer>();
				IntegerList.add(CATEGORYArr.length);
				IntegerList.add(FD_LEVELArr.length);
				IntegerList.add(EXPLANATIONArr.length);
				IntegerList.add(RECOMMENDArr.length);

				int maxCount = Collections.max(IntegerList);
				if(maxCount > 1){
					int firstRow = i + 2;
					for(int k=0; k<maxCount ; k++){
						row = sheet1.createRow(i+2);

						cell = row.createCell(1);
						cell.setCellStyle(cellStyle);
						cell.setCellValue(l+1);

						cell = row.createCell(2);
						cell.setCellStyle(cellStyle);
						if(CATEGORYArr.length > k){
							cell.setCellValue(CATEGORYArr[k]);
						} else {
							cell.setCellValue("");
						}

						cell = row.createCell(3);
						cell.setCellStyle(cellStyle);
						if(FD_LEVELArr.length > k){
							cell.setCellValue(FD_LEVELArr[k]);
						} else {
							cell.setCellValue("");
						}

						cell = row.createCell(4);
						cell.setCellStyle(cellStyle);
						if(EXPLANATIONArr.length > k){
							cell.setCellValue(EXPLANATIONArr[k]);
						} else {
							cell.setCellValue("");
						}

						cell = row.createCell(5);
						cell.setCellStyle(cellStyle);
						if(RECOMMENDArr.length > k){
							cell.setCellValue(RECOMMENDArr[i]);
						} else {
							cell.setCellValue("");
						}

						i++;
					}
					int lastRow = i + 1;
					sheet1.addMergedRegion(new CellRangeAddress(firstRow, lastRow, 1, 1));
				} else {
					row = sheet1.createRow(i+2);

					cell = row.createCell(1);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(l+1);

					cell = row.createCell(2);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(CATEGORY);

					cell = row.createCell(3);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(FD_LEVEL);

					cell = row.createCell(4);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(EXPLANATION);

					cell = row.createCell(5);
					cell.setCellStyle(cellStyle);
					cell.setCellValue(RECOMMEND);

					i++;
				}
				l++;
			}
		} else {
			//	출력 row 생성
			row = sheet1.createRow(2);
			sheet1.addMergedRegion(new CellRangeAddress(2, 2, 1, 5));

			cell = row.createCell(1);
			cell.setCellStyle(cellStyle);
			cell.setCellValue("데이터가 존재하지 않습니다.");
		}

		sheet1.setColumnWidth(1, 2000);
		sheet1.setColumnWidth(2, 10000);
		sheet1.setColumnWidth(3, 5000);
		sheet1.setColumnWidth(4, 15000);
		sheet1.setColumnWidth(5, 15000);
		//	\\취약점 명세 - VulnerabilitySpecification


		
		
		//	취약점 예외적용 리스트 - VulnerabilitySuppressList
//		SXSSFSheet sheet3 = (SXSSFSheet) workbook.createSheet("취약점 예외적용 리스트");
//		sheet3.setRandomAccessWindowSize(SXSSFWorkbook.DEFAULT_WINDOW_SIZE);
//		//	출력 row 생성
//		row = sheet3.createRow(1);
//
//		//	출력 cell 생성
//		row.createCell(1).setCellValue("No.");
//		row.createCell(2).setCellValue("취약점 명");
//		row.createCell(3).setCellValue("취약점 레벨");
//		row.createCell(4).setCellValue("취약점 ID");
//		row.createCell(5).setCellValue("ANALYSIS IID");
//		row.createCell(6).setCellValue("파일 명");
//		row.createCell(7).setCellValue("유지/변경");
//		row.createCell(8).setCellValue("도메인");
//		row.createCell(9).setCellValue("줄 번호");
//		row.createCell(10).setCellValue("Code");
//		row.createCell(11).setCellValue("Abstract");
//		row.createCell(12).setCellValue("사용자 ID");
//		row.createCell(13).setCellValue("이름");
//		row.createCell(14).setCellValue("부서");
//		row.createCell(15).setCellValue("점검일");
//		row.createCell(16).setCellValue("예외사유");
//		row.createCell(17).setCellValue("예외처리일");
//
//		if(VulnerabilitySuppressCnt > 0){
//			int i=0, l=0;
//			for(HashMap<String, Object> hashMap : VulnerabilitySuppressList){
//				String CATEGORY = ObjectUtils.toString(hashMap.get("CATEGORY")).trim();
//				String FD_LEVEL = returnLEVEL(ObjectUtils.toString(hashMap.get("FD_LEVEL")).trim());
//				String B_BUILDID = ObjectUtils.toString(hashMap.get("B_BUILDID")).trim();
//				String FD_FPATH = ObjectUtils.toString(hashMap.get("FD_FPATH")).trim();
//				String FD_DIVISION = ObjectUtils.toString(hashMap.get("FD_DIVISION")).trim();
//				String FD_DOMAIN = ObjectUtils.toString(hashMap.get("FD_DOMAIN")).trim();
//				String FD_ANALYSISIID = ObjectUtils.toString(hashMap.get("FD_ANALYSISIID")).trim();
//				String FD_LINENO = ObjectUtils.toString(hashMap.get("FD_LINENO")).trim();
//				String FD_CODE = ObjectUtils.toString(hashMap.get("FD_CODE")).trim();
//				String FD_ABSTRACT = ObjectUtils.toString(hashMap.get("FD_ABSTRACT")).trim();
//				String U_ID = ObjectUtils.toString(hashMap.get("U_ID")).trim();
//				String U_NAME = ObjectUtils.toString(hashMap.get("U_NAME")).trim();
//				String U_TEAM = ObjectUtils.toString(hashMap.get("U_TEAM")).trim();
//				String FD_REGDATE = ObjectUtils.toString(hashMap.get("FD_REGDATE")).trim();
//				String FD_SUPPRESS_COMMENTS = ObjectUtils.toString(hashMap.get("FD_SUPPRESS_COMMENTS")).trim();
//				String FD_SUPPRESS_REGDATE = ObjectUtils.toString(hashMap.get("FD_SUPPRESS_REGDATE")).trim();
//
//				String[] CATEGORYArr = returnValueArr(CATEGORY);
//				String[] FD_LEVELArr = returnValueArr(FD_LEVEL);
//				String[] B_BUILDIDArr = returnValueArr(B_BUILDID);
//				String[] FD_FPATHArr = returnValueArr(FD_FPATH);
//				String[] FD_DIVISIONArr = returnValueArr(FD_DIVISION);
//				String[] FD_DOMAINArr = returnValueArr(FD_DOMAIN);
//				String[] FD_ANALYSISIIDArr = returnValueArr(FD_ANALYSISIID);
//				String[] FD_LINENOArr = returnValueArr(FD_LINENO);
//				String Code = "";
//				String[] FD_CODEArr = FD_CODE.split("\n");
//				for(int j=0; j<FD_CODEArr.length; j++){
//					int LINENO = Integer.parseInt(FD_LINENO) + j - 2;
//					Code += (LINENO + ":  " + FD_CODEArr[j].trim() +"\n");
//				}
//				String[] CodeArr = returnValueArr(Code);
//				String[] FD_ABSTRACTArr = returnValueArr(FD_ABSTRACT);
//				String[] U_IDArr = returnValueArr(U_ID);
//				String[] U_NAMEArr = returnValueArr(U_NAME);
//				String[] U_TEAMArr = returnValueArr(U_TEAM);
//				String[] FD_REGDATEArr = returnValueArr(FD_REGDATE);
//				String[] FD_SUPPRESS_COMMENTSArr = returnValueArr(FD_SUPPRESS_COMMENTS);
//				String[] FD_SUPPRESS_REGDATEArr = returnValueArr(FD_SUPPRESS_REGDATE);
//
//				ArrayList<Integer> IntegerList = new ArrayList<Integer>();
//				List<String[]> stringArrays = new ArrayList<>();
//				stringArrays.add(CATEGORYArr);
//				stringArrays.add(FD_LEVELArr);
//				stringArrays.add(B_BUILDIDArr);
//				stringArrays.add(FD_FPATHArr);
//				stringArrays.add(FD_DIVISIONArr);
//				stringArrays.add(FD_DOMAINArr);
//				stringArrays.add(FD_ANALYSISIIDArr);
//				stringArrays.add(FD_LINENOArr);
//				stringArrays.add(CodeArr);
//				stringArrays.add(FD_ABSTRACTArr);
//				stringArrays.add(U_IDArr);
//				stringArrays.add(U_NAMEArr);
//				stringArrays.add(U_TEAMArr);
//				stringArrays.add(FD_REGDATEArr);
//				stringArrays.add(FD_SUPPRESS_COMMENTSArr);
//				stringArrays.add(FD_SUPPRESS_REGDATEArr);
//				for(String[] arr : stringArrays) {
//					if(arr != null) {
//						IntegerList.add(arr.length);
//					}
//				}
//
//				int maxCount = Collections.max(IntegerList);
//				if(maxCount > 1){
//					int firstRow = i + 2;
//					for(int k=0; k<maxCount ; k++){
//						//	출력 row 생성
//						row = sheet3.createRow(i+2);
//
//						cell = row.createCell(1);
//						cell.setCellStyle(cellStyle);
//						cell.setCellValue(l+1);
//
//						cell = row.createCell(2);
//						cell.setCellStyle(cellStyle);
//						if(CATEGORYArr.length > k){
//							cell.setCellValue(CATEGORYArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(3);
//						cell.setCellStyle(cellStyle);
//						if(FD_LEVELArr.length > k){
//							cell.setCellValue(FD_LEVELArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(4);
//						cell.setCellStyle(cellStyle);
//						if(B_BUILDIDArr.length > k){
//							cell.setCellValue(B_BUILDIDArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(5);
//						cell.setCellStyle(cellStyle);
//						if(FD_ANALYSISIIDArr.length > k){
//							cell.setCellValue(FD_ANALYSISIIDArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(6);
//						cell.setCellStyle(cellStyle);
//						if(FD_FPATHArr.length > k){
//							cell.setCellValue(FD_FPATHArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(7);
//						cell.setCellStyle(cellStyle);
//						if(FD_DIVISIONArr.length > k){
//							cell.setCellValue(FD_DIVISIONArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(8);
//						cell.setCellStyle(cellStyle);
//						if(FD_DOMAINArr.length > k){
//							cell.setCellValue(FD_DOMAINArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(9);
//						cell.setCellStyle(cellStyle);
//						if(FD_LINENOArr.length > k){
//							cell.setCellValue(FD_LINENOArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(10);
//						cell.setCellStyle(cellStyle);
//						if(CodeArr.length > k){
//							cell.setCellValue(CodeArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(11);
//						cell.setCellStyle(cellStyle);
//						if(FD_ABSTRACTArr.length > k){
//							cell.setCellValue(FD_ABSTRACTArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(12);
//						cell.setCellStyle(cellStyle);
//						if(U_IDArr.length > k){
//							cell.setCellValue(U_IDArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(13);
//						cell.setCellStyle(cellStyle);
//						if(U_NAMEArr.length > k){
//							cell.setCellValue(U_NAMEArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(14);
//						cell.setCellStyle(cellStyle);
//						if(U_TEAMArr.length > k){
//							cell.setCellValue(U_TEAMArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(15);
//						cell.setCellStyle(cellStyle);
//						if(FD_REGDATEArr.length > k){
//							cell.setCellValue(FD_REGDATEArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(16);
//						cell.setCellStyle(cellStyle);
//						if(FD_SUPPRESS_COMMENTSArr.length > k){
//							cell.setCellValue(FD_SUPPRESS_COMMENTSArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						cell = row.createCell(17);
//						cell.setCellStyle(cellStyle);
//						if(FD_SUPPRESS_REGDATEArr.length > k){
//							cell.setCellValue(FD_SUPPRESS_REGDATEArr[k]);
//						} else {
//							cell.setCellValue("");
//						}
//
//						i++;
//					}
//					int lastRow = i + 1;
//					sheet3.addMergedRegion(new CellRangeAddress(firstRow, lastRow, 1, 1));
//				} else {
//					//	출력 row 생성
//					row = sheet3.createRow(i+2);
//
//					cell = row.createCell(1);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(l+1);
//
//					cell = row.createCell(2);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(CATEGORY);
//
//					cell = row.createCell(3);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_LEVEL);
//
//					cell = row.createCell(4);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(B_BUILDID);
//
//					cell = row.createCell(5);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_ANALYSISIID);
//
//					cell = row.createCell(6);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_FPATH);
//
//					cell = row.createCell(7);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_DIVISION);
//
//					cell = row.createCell(8);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_DOMAIN);
//
//					cell = row.createCell(9);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_LINENO);
//
//					cell = row.createCell(10);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(Code);
//
//					cell = row.createCell(11);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_ABSTRACT);
//
//					cell = row.createCell(12);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(U_ID);
//
//					cell = row.createCell(13);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(U_NAME);
//
//					cell = row.createCell(14);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(U_TEAM);
//
//					cell = row.createCell(15);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_REGDATE);
//
//					cell = row.createCell(16);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_SUPPRESS_COMMENTS);
//
//					cell = row.createCell(17);
//					cell.setCellStyle(cellStyle);
//					cell.setCellValue(FD_SUPPRESS_REGDATE);
//
//					i++;
//				}
//				l++;
//			}
//		} else {
//			//	출력 row 생성
//			row = sheet3.createRow(2);
//			sheet3.addMergedRegion(new CellRangeAddress(2, 2, 1, 17));
//
//			cell = row.createCell(1);
//			cell.setCellStyle(cellStyle);
//			cell.setCellValue("데이터가 존재하지 않습니다.");
//		}
//
//		sheet3.setColumnWidth(1, 2000);
//		sheet3.setColumnWidth(2, 10000);
//		sheet3.setColumnWidth(3, 5000);
//		sheet3.setColumnWidth(4, 9000);
//		sheet3.setColumnWidth(5, 9000);
//		sheet3.setColumnWidth(6, 5000);
//		sheet3.setColumnWidth(7, 3000);
//		sheet3.setColumnWidth(8, 5000);
//		sheet3.setColumnWidth(9, 2000);
//		sheet3.setColumnWidth(10, 15000);
//		sheet3.setColumnWidth(11, 15000);
//		sheet3.setColumnWidth(12, 3000);
//		sheet3.setColumnWidth(13, 3000);
//		sheet3.setColumnWidth(14, 7000);
//		sheet3.setColumnWidth(15, 7000);
//		sheet3.setColumnWidth(16, 7000);
//		sheet3.setColumnWidth(17, 7000);
		//	\\취약점 예외적용 리스트 - VulnerabilitySuppressList
		
		FileOutputStream fos = null;
		try {
			fos = new FileOutputStream(destFileName);
			workbook.write(fos);
		} catch (FileNotFoundException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		} finally {
			if(fos != null){ try { fos.close(); isMake = true;} catch (IOException e) { logger.error(e.getMessage());} }
		}
		
		return isMake;
	}
	
	public static String[] returnValueArr(String value){
		//	throw new IllegalArgumentException("The maximum length of cell contents (text) is 32,767 characters");
		int MAXIMUM_LEN = 32767;
		if( !StringUtils.isEmpty(ObjectUtils.toString(value).trim())){
			int valueLen = value.length();
			
			int resultDivision = valueLen / MAXIMUM_LEN;
			String[] returnValueArr = new String[resultDivision + 1];
			for(int i=0; i<=resultDivision; i++){
				if(i == resultDivision){
					returnValueArr[i] = value.substring(MAXIMUM_LEN * i, value.length());
				} else {
					returnValueArr[i] =  value.substring(MAXIMUM_LEN * i, (MAXIMUM_LEN * (i+1)));
				}
			}
			
			return returnValueArr;
		} else {
			return null;
		}
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/SuppressHistory", method=RequestMethod.POST)
	public JSONObject SuppressHistory(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }

		String FD_ID = ObjectUtils.toString(params.get("FD_ID")).trim();
		if(StringUtils.isEmpty(FD_ID)){ return null; }

		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return null; }

		ArrayList<HashMap<String, Object>> HistoryList = null;

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_ID", FD_ID);

		// 전수
		if(B_BUILDTYPE.equals("1")){
			HistoryList = analysisResultsDetailService.selectJunsuFprSuppressHistory(dbObjParams);
		}
		else
		{
			HistoryList = analysisResultsDetailService.selectFprSuppressHistory(dbObjParams);
		}


		String jArr = JSONArray.toJSONString(HistoryList) ;


		JSONObject jObj = new JSONObject();
		jObj.put("result", jArr);

		return jObj;
	}
	// 20220128 예외요청현황 showHistory 변경시작
	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/SuppressHistory2", method=RequestMethod.POST)
	public JSONObject SuppressHistory2(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }

		String FD_ID = ObjectUtils.toString(params.get("FD_ID")).trim();
		if(StringUtils.isEmpty(FD_ID)){ return null; }

		ArrayList<HashMap<String, Object>> HistoryList = null;

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_ID", FD_ID);


		HistoryList = analysisResultsDetailService.selectFprSuppressHistory(dbObjParams);

		String jArr = JSONArray.toJSONString(HistoryList) ;


		JSONObject jObj = new JSONObject();
		jObj.put("result", jArr);

		return jObj;
	}
	// 20220128 예외요청현황 showHistory 변경종료



	@RequestMapping(value="/AnalysisResultsDetail/FileDetail", method=RequestMethod.POST)
	public String AnalysisResultsDetailShowFile(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }

		String fileName = ObjectUtils.toString(params.get("fileName")).trim();
		String fileHash = ObjectUtils.toString(params.get("fileHash")).trim();

		if( fileName == "")
		{
			return "redirect:/j_spring_security_logout";
		}
		else if( fileHash == "")
		{
			return "redirect:/j_spring_security_logout";
		}

		Map<String, Object> dbParams = new HashMap<>();
		dbParams.put("fileName", fileName);
		dbParams.put("fileHash", fileHash);

		String FL_ID = analysisResultsDetailService.selectFLID(dbParams);

		if (ObjectUtils.toString(FL_ID) == "") {
			return "redirect:/j_spring_security_logout";
		}


		model.addAttribute("FL_ID", FL_ID);
		model.addAttribute("B_BUILDTYPE", "0");


		int defaultPageRows = 10;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("defaultPageRows")).trim())){
			defaultPageRows = Integer.parseInt(ObjectUtils.toString(params.get("defaultPageRows")).trim());
		}

		int currentPageNo = 1;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
			currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
		}

		model.addAttribute("currentPageNo", currentPageNo);


		Map<String, String> searchFilter = new HashMap<>();
		searchFilter.put("searchFortifyID", null);
		searchFilter.put("searchLevel", null);
		searchFilter.put("searchCategory", null);
		searchFilter.put("searchDomain", null);
		searchFilter.put("searchDivision", null);
		searchFilter.put("searchExceptionStatus", null);
		searchFilter.put("searchSuppress", null);

		model.addAttribute("searchFilter", searchFilter);


		Analysis(FL_ID, defaultPageRows, currentPageNo, req, model, searchFilter);

		String page = CommonUtils.getPage(req, "AnalysisResultsDetail");
		return page;

	}


	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/searchResultDetail",method=RequestMethod.POST)
	public JSONObject searchResultDetail(HttpServletRequest req,@RequestParam HashMap<String,Object> params){


		// 사용자검증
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

		// 분석결과상세 조회
		String FL_ID = ObjectUtils.toString(params.get("idx")).trim();
		if(StringUtils.isEmpty(FL_ID)){
			return null;
		}
		dbObjParams.put("FL_ID",FL_ID);

		String B_BUILDTYPE = ObjectUtils.toString(params.get("buildType")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){
			return null;
		}
		dbObjParams.put("B_BUILDTYPE",B_BUILDTYPE);

		// Search Filter
		String searchFortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim().equals("") ? null :  ObjectUtils.toString(params.get("searchFortifyID")).trim();
		String searchLevel = ObjectUtils.toString(params.get("searchLevel")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchLevel")).trim();
		String searchCategory = ObjectUtils.toString(params.get("searchCategory")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchCategory"));
		String searchFilePath = ObjectUtils.toString(params.get("searchFilePath")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchFilePath")).trim();
		String searchDomain = ObjectUtils.toString(params.get("searchDomain")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDomain")).trim();
		String searchDivision = ObjectUtils.toString(params.get("searchDivision")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchDivision")).trim();
		String searchExceptionStatus = ObjectUtils.toString(params.get("searchExceptionStatus")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchExceptionStatus")).trim();
		String searchSuppress = ObjectUtils.toString(params.get("searchSuppress")).trim().equals("") ? null : ObjectUtils.toString(params.get("searchSuppress")).trim();

		if( searchLevel != null && "-".equals(searchLevel))
		{
			searchLevel = null;
		}

		if( searchSuppress != null && "-".equals(searchSuppress))
		{
			searchSuppress = null;
		}

		if( !StringUtils.isEmpty(searchFortifyID) ){
			dbObjParams.put("FD_ANALYSISIID",searchFortifyID);
		}

		if( !StringUtils.isEmpty(searchLevel) ){
			dbObjParams.put("FD_LEVEL",searchLevel);
		}

		if( !StringUtils.isEmpty(searchCategory) ){
			dbObjParams.put("CATEGORY",searchCategory);
		}

		if( !StringUtils.isEmpty(searchFilePath) ){
			dbObjParams.put("FD_FPATH",searchFilePath);
		}

		if( !StringUtils.isEmpty(searchDomain) ){
			dbObjParams.put("FD_DOMAIN",searchDomain);
		}

		if( !StringUtils.isEmpty(searchDivision) ){
			dbObjParams.put("FD_DIVISION",searchDivision);
		}

		if( !StringUtils.isEmpty(searchExceptionStatus) ){
			dbObjParams.put("FS_EXCEPTION_STATUS",searchExceptionStatus);
		}

		if( !StringUtils.isEmpty(searchSuppress) ){
			dbObjParams.put("FS_SUPPRESS",searchSuppress);
		}

		ArrayList<HashMap<String, Object>> selectFprDetail = new ArrayList<>();

		int totCnt = 0;

		HttpSession session = req.getSession();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		//	사용자
		String FD_SUPPRESS = null;
		if(userLevel.equals("0")){ FD_SUPPRESS = "0"; }
		//	관리자
		else if(userLevel.equals("1")){ }
		dbObjParams.put("FD_SUPPRESS", FD_SUPPRESS);

		if(B_BUILDTYPE.equals("0")){
			selectFprDetail = analysisResultsDetailService.selectFprDetail(dbObjParams);
			totCnt = analysisResultsDetailService.selectFprDetailCnt(dbObjParams);
		}

		if(B_BUILDTYPE.equals("1")){
			selectFprDetail = analysisResultsDetailService.selectJunsuFprDetail(dbObjParams);
			totCnt = analysisResultsDetailService.selectJunsuFprDetailCnt(dbObjParams);
		}

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",selectFprDetail);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/createAdminComment",method = RequestMethod.POST)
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

		// 파라미터검증
		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(FL_ID.isEmpty()){
			jObj.put("msg","FL_ID는 필수정보입니다.");
			return jObj;
		}
		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(B_BUILDTYPE.isEmpty()){
			jObj.put("msg","B_BUILDTYPE은 필수정보입니다.");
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

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		HashMap<String, Object> dbHistoryParams = new HashMap<String, Object>();

		// ADMIN_COMMENT INSERT
		if(B_BUILDTYPE.equals("0")){
			for(HashMap<String,Object> dataListMap : dataList){

				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				String ADMIN_COMMENT = ObjectUtils.toString(dataListMap.get("ADMIN_COMMENT")).trim();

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
	@RequestMapping(value="/AnalysisResultsDetail/selectSuppressHistoryByFName",method = RequestMethod.POST)
	public JSONObject selectSuppressHistoryByFName(HttpServletRequest req, @RequestBody HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return null;
		}

		// DB접근객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<>();
		dbObjParams.put("FD_FNAME", (String) params.get("FNAME"));
		dbObjParams.put("CATEGORY", (String) params.get("CATEGORY"));

		jObj.put("result",analysisResultsDetailService.selectSuppressHistoryByFName(dbObjParams));

		return jObj;
	}

	@ResponseBody
	@RequestMapping("/AnalysisResultDetail/specialLeaderApprovalRequest")
	public JSONObject specialLeaderApprovalRequest(HttpServletRequest req, @RequestParam HashMap<String, Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 사용자 검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(!isAuthorizedUser){
			return null;
		}

		// 전수,일반 체크
		String B_BUILDTYPE = ObjectUtils.toString( params.get("B_BUILDTYPE") ).trim();

		// Special User 체크
		String specialUser = ObjectUtils.toString( params.get("specialUser") ).trim();

		// dataStr parsing
		String dataStr = ObjectUtils.toString(params.get("DATALIST")).trim();
		JSONArray jDataArr = new JSONArray();
		JSONParser jsonParser = new JSONParser();
		try {
			jDataArr = (JSONArray) jsonParser.parse(dataStr);
		} catch (ParseException e) {
			logger.error(e.getMessage());
		}
		ArrayList<String> dataList = new ArrayList<>();
		jDataArr.forEach(item -> dataList.add(String.valueOf(item)));
		if(dataList.isEmpty()){ return null; }
		Collections.sort(dataList);
		HttpSession session = req.getSession();
		String U_ID = ObjectUtils.toString( session.getAttribute("UID")).trim();

		HashMap<String,Object> dbObjParams = new HashMap<>();
		dbObjParams.put("APPROVAL_USER", U_ID);
		dbObjParams.put("specialUser",specialUser);

		dataList.forEach( fdId -> {
			if("0".equals(B_BUILDTYPE)){
				dbObjParams.put("fdId",fdId);
				analysisResultsDetailService.createLeaderApprovalHistory(dbObjParams);
				analysisResultsDetailService.requestApprovalToSpecialUser(dbObjParams);
			}else if("1".equals(B_BUILDTYPE)){
				dbObjParams.put("fdId",fdId);
				analysisResultsDetailService.createJunsuLeaderApprovalHistory(dbObjParams);
				analysisResultsDetailService.requestJunsuApprovalToSpecialUser(dbObjParams);
			}
		});

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisResultsDetail/SpecialLeaderSuppressSubmit", method=RequestMethod.POST)
	public JSONObject SpecialLeaderSuppressSubmit(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return null; }

		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return null; }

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

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		//	빌드 타입(0:일반, 1:전수, 2:긴급)	분기
		if(B_BUILDTYPE.equals("1")){
			String B_ID = analysisResultsDetailService.getJunsuBuildBID(FL_ID);
			for(HashMap<String, Object> dataListMap : dataList){
				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();

				//	TB_FPRDETAIL 취약점 예외처리 내용 수정
				dbObjParams.clear();
				dbObjParams.put("FL_ID", FL_ID);
				dbObjParams.put("FD_ID", FD_ID);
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

				//	각 B_ID에 엮여있는 TB_JUNSU_FPRDETAIL의 IID값들에 대해 모두 취약점 동기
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
						dbObjParams.put("APPROVAL_STATUS", "40");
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
						dbObjParams.put("APPROVAL_STATUS", "40");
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

			for(HashMap<String,Object> dataListMap : dataList){
				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				String ADMIN_COMMENT = ObjectUtils.toString(dataListMap.get("ADMIN_COMMENT")).trim();

				dbObjParams.clear();
				dbObjParams.put("J_FL_ID", FL_ID);
				dbObjParams.put("J_FD_ID", FD_ID);
				dbObjParams.put("FD_ADMIN_COMMENT", ADMIN_COMMENT);
				analysisResultsDetailService.updateJunsuComments(dbObjParams);

				// 결제 로그 업데이트
				String S_ID = analysisResultsDetailService.getJunsuSIDForHistory(dbObjParams);
				dbObjParams.put("S_ID",S_ID);
				analysisResultsDetailService.updateJunsuCommentsHistory(dbObjParams);
			}
			// end "1"

		} else {
			String B_ID = analysisResultsDetailService.getBuildBID(FL_ID);
			for(HashMap<String, Object> dataListMap : dataList){
				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();

				//	TB_FPRDETAIL 취약점 예외처리 내용 수정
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
						dbObjParams.put("APPROVAL_STATUS", "40");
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
						dbObjParams.put("APPROVAL_STATUS", "40");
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

			for(HashMap<String,Object> dataListMap : dataList){

				String FD_ID = ObjectUtils.toString(dataListMap.get("FD_ID")).trim();
				String ADMIN_COMMENT = ObjectUtils.toString(dataListMap.get("ADMIN_COMMENT")).trim();

				dbObjParams.clear();
				dbObjParams.put("FL_ID", FL_ID);
				dbObjParams.put("FD_ID", FD_ID);
				dbObjParams.put("FD_ADMIN_COMMENT", ADMIN_COMMENT);
				analysisResultsDetailService.updateComments(dbObjParams);
				// 결제 로그 업데이트
				String S_ID = analysisResultsDetailService.getSIDForHistory(dbObjParams);
				dbObjParams.put("S_ID",S_ID);
				analysisResultsDetailService.updateCommentsHistory(dbObjParams);
			}


		}//	\\else

		JSONObject jObj = new JSONObject();
		return jObj;

	}


	@RequestMapping(value="/AnalysisResultsDetail/BuildLogDownload", method=RequestMethod.POST)
	public void BuildLogDownload(
			HttpServletRequest req
			, HttpServletResponse res
			, @RequestParam HashMap<String, Object> params){

		if(!CommonUtils.isAuthorizedUser(req)){ return;}

		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return; }

		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return; }

		String fileName = null;
		HashMap<String,Object> analysisInfo = null;
		String secureboardManagementHomedir = PropVO.SECUREBOARD_MANAGEMENT_HOMEDIR;
		// 빌드 타입(0:일반, 1:전수) 분기
		if (B_BUILDTYPE.equals("1")) {
			analysisInfo = analysisResultsDetailService.selectJunsuAnalysisInfo(FL_ID);
		} else {
			analysisInfo = analysisResultsDetailService.selectAnalysisInfo(FL_ID);
		}
		String B_BUILDID = ObjectUtils.toString(analysisInfo.get("B_BUILDID")).trim();
		String B_REGDATE = ObjectUtils.toString(analysisInfo.get("B_REGDATE")).trim();
		String ID = ObjectUtils.toString(analysisInfo.get("ID")).trim();
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
		LocalDateTime dateTime = LocalDateTime.parse(B_REGDATE, formatter);
		String year = String.valueOf(dateTime.getYear());
		String month = String.format("%02d", dateTime.getMonthValue());
		String day = String.format("%02d", dateTime.getDayOfMonth());
		fileName = secureboardManagementHomedir + File.separator + "Build" + File.separator + year + File.separator + month + File.separator + day + File.separator + ID + File.separator +B_BUILDID;

		File buildLogDir = new File(fileName);
		// 압축 파일 생성 및 다운로드
		if (buildLogDir.exists() && buildLogDir.isDirectory()) {
			String zipFileName = buildLogDir.getName() + "_Build.zip";
			File zipFile = new File(buildLogDir.getParent(), zipFileName);
			try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
				zipDirectory(buildLogDir, buildLogDir.getName(), zos);
			} catch (IOException e) {
				logger.error("Error creating ZIP file: " + e.getMessage());
				return;
			}

			// 응답 헤더 설정
			res.setHeader("Content-Disposition", "attachment;filename=\"" + zipFileName + "\";");
			res.setHeader("Content-Transfer-Encoding", "binary");
			res.setContentType("application/zip");

			// 압축 파일 다운로드
			try (OutputStream out = res.getOutputStream(); FileInputStream fis = new FileInputStream(zipFile)) {
				FileCopyUtils.copy(fis, out);
				out.flush();
			} catch (IOException e) {
				logger.info(e.getMessage());
			} finally {
				// 압축 파일 삭제
				zipFile.delete();
			}
		}
	}

	private void zipDirectory(File folder, String parentFolder, ZipOutputStream zos) throws IOException {
		File[] files = folder.listFiles();
		for (File file : files) {
			if (file.isDirectory()) {
				zipDirectory(file, parentFolder + "/" + file.getName(), zos);
				continue;
			}
			zos.putNextEntry(new ZipEntry(parentFolder + "/" + file.getName()));
			try (FileInputStream fis = new FileInputStream(file)) {
				byte[] buffer = new byte[1024];
				int len;
				while ((len = fis.read(buffer)) > 0) {
					zos.write(buffer, 0, len);
				}
			}
			zos.closeEntry();
		}
	}

	@RequestMapping(value="/AnalysisResultsDetail/AnalysisLogDownload", method=RequestMethod.POST)
	public void AnalysisLogDownload(
			HttpServletRequest req
			, HttpServletResponse res
			, @RequestParam HashMap<String, Object> params){

		if(!CommonUtils.isAuthorizedUser(req)){ return;}

		String FL_ID = ObjectUtils.toString(params.get("FL_ID")).trim();
		if(StringUtils.isEmpty(FL_ID)){ return; }

		String B_BUILDTYPE = ObjectUtils.toString(params.get("B_BUILDTYPE")).trim();
		if(StringUtils.isEmpty(B_BUILDTYPE)){ return; }

		String fileName = null;
		HashMap<String,Object> analysisInfo = null;
		String secureboardManagementHomedir = PropVO.SECUREBOARD_MANAGEMENT_HOMEDIR;
		// 빌드 타입(0:일반, 1:전수) 분기
		if (B_BUILDTYPE.equals("1")) {
			analysisInfo = analysisResultsDetailService.selectJunsuAnalysisInfo(FL_ID);
		} else {
			analysisInfo = analysisResultsDetailService.selectAnalysisInfo(FL_ID);
		}
		String B_BUILDID = ObjectUtils.toString(analysisInfo.get("B_BUILDID")).trim();
		String B_REGDATE = ObjectUtils.toString(analysisInfo.get("B_REGDATE")).trim();
		String ID = ObjectUtils.toString(analysisInfo.get("ID")).trim();
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
		LocalDateTime dateTime = LocalDateTime.parse(B_REGDATE, formatter);
		String year = String.valueOf(dateTime.getYear());
		String month = String.format("%02d", dateTime.getMonthValue());
		String day = String.format("%02d", dateTime.getDayOfMonth());
		fileName = secureboardManagementHomedir + File.separator + "Analysis" + File.separator + year + File.separator + month + File.separator + day + File.separator + ID + File.separator +B_BUILDID;

		File analysisLogDir = new File(fileName);
		// 압축 파일 생성 및 다운로드
		if (analysisLogDir.exists() && analysisLogDir.isDirectory()) {
			String zipFileName = analysisLogDir.getName() + "_Analysis.zip";
			File zipFile = new File(analysisLogDir.getParent(), zipFileName);
			try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
				zipDirectory(analysisLogDir, analysisLogDir.getName(), zos);
			} catch (IOException e) {
				logger.error("Error creating ZIP file: " + e.getMessage());
				return;
			}

			// 응답 헤더 설정
			res.setHeader("Content-Disposition", "attachment;filename=\"" + zipFileName + "\";");
			res.setHeader("Content-Transfer-Encoding", "binary");
			res.setContentType("application/zip");

			// 압축 파일 다운로드
			try (OutputStream out = res.getOutputStream(); FileInputStream fis = new FileInputStream(zipFile)) {
				FileCopyUtils.copy(fis, out);
				out.flush();
			} catch (IOException e) {
				logger.info(e.getMessage());
			} finally {
				// 압축 파일 삭제
				zipFile.delete();
			}
		}
	}



}
