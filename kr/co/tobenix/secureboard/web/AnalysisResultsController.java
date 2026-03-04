package kr.co.tobenix.secureboard.web;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import kr.co.tobenix.secureboard.service.AnalysisResultsService;
import kr.co.tobenix.secureboard.service.ProjectManagementsService;
import kr.co.tobenix.secureboard.util.CommonUtils;

import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;

import org.springframework.web.bind.annotation.ResponseBody;

/**
 * @Description	시큐어보드 > 분석결과 조회(사용자, 관리자)
 * @since 2018. 01.10
 */
@Controller
public class AnalysisResultsController {
	
	private final static Logger logger = Logger.getLogger(AnalysisResultsController.class);

	@Resource(name="analysisResultsService")
	private AnalysisResultsService analysisResultsService;

	@Resource(name = "projectManagementsService")
	private ProjectManagementsService projectManagementsService;
	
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
	
	@RequestMapping(value="/AnalysisResults")
	public String AnalysisResults(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){
		
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);

		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		
		dbObjParams.clear();
		//	U_ID
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		
		ArrayList<HashMap<String, Object>> projectList = new ArrayList<HashMap<String, Object>>();

		boolean isSpecial = false;

		//	사용자 권한
		switch (userLevel) {
			// 사용자
			case "0":
            	projectList = analysisResultsService.selectProjectListByUId(UID);
            	break;
            // 관리자
            case "1":
            	projectList = analysisResultsService.selectProjectList();
                break;
			// 팀관리자
			case "2":

				dbObjParams.put("U_ID", UID);
				

				List<Map<String, Object>> projectLeader = projectManagementsService.selectSpecialUsers(dbObjParams);

				if( projectLeader.size() > 0)
					isSpecial = true;

				if( isSpecial )
				{
					projectList = analysisResultsService.selectProjectList();

					//dbObjParams.put("isSpecial", "Y");
				}
				else
				{
					projectList = analysisResultsService.selectProjectListByUId(UID);

					dbObjParams.put("isSpecial", "N");
				}

				break;
		}		
		model.addAttribute("projectList", projectList);

		String page = CommonUtils.getPage(req, "AnalysisResults");

		// isSupress 여부
		String isSupress = ObjectUtils.toString(params.get("isSupress")).trim();
		model.addAttribute("isSupress",isSupress);

		return page;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisResult/deleteFortifyID", method= RequestMethod.POST)
	public JSONObject deleteFortifyID( HttpServletRequest req, @RequestParam(value="FLID[]") String[] arrFLID, @RequestParam(value="BUILDTYPE[]") char[] arrBUILDTYPE){
		try
		{
			for(int i = 0 ; i < arrFLID.length ; i++)
			{
				String FLID = arrFLID[i];

				//logger.info(FLID);
				if (arrBUILDTYPE[i] == '0') {
					analysisResultsService.deleteFortifyID(FLID);
				} else if (arrBUILDTYPE[i] == '1') {
					analysisResultsService.deleteJunsuFortifyID(FLID);
				}
				//analysisResultsService.deleteFortifyID(FLID);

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

	@ResponseBody
	@RequestMapping(value="/AnalysisResult/selectSupress", method=RequestMethod.POST)
	public JSONObject selectSupress(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		//	U_ID
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		int supressCount = 0;

		try
		{
			// 예외 요청 건수 확인
			HashMap<String, Object> supressParams = new HashMap<String, Object>();
			supressParams.put("U_ID", UID);
			supressCount = analysisResultsService.selectSupressCount(supressParams);

			if( "1".equals( userLevel ))
			{
				int supressJunsuCount = analysisResultsService.selectJunsuSupressCount(supressParams);

				supressCount += supressJunsuCount;
			}

		}
		catch (Exception ex)
		{
			logger.error((ex.toString()));

            return null;
		}

		JSONObject jObj = new JSONObject();
		jObj.put("result", supressCount);
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisResult/selectSupressReject", method=RequestMethod.POST)
	public JSONObject selectSupressReject(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		//	U_ID
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();


		int supressCount = 0;

		try
		{
			// 예외 요청 건수 확인
			HashMap<String, Object> supressParams = new HashMap<String, Object>();
			supressParams.put("U_ID", UID);
			supressCount = analysisResultsService.selectSupressRejectCount(supressParams);

		}
		catch (Exception ex)
		{
			logger.error((ex.toString()));

			return null;
		}

		JSONObject jObj = new JSONObject();
		jObj.put("result", supressCount);
		return jObj;
	}



	@ResponseBody
	@RequestMapping(value="/AnalysisResult/searchResult",method = RequestMethod.POST)
	public JSONObject searchResult(HttpServletRequest req, @RequestParam HashMap<String, Object> params){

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
		int indexStart = 1;
		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
			indexStart =  Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
			indexStart++;
		}
		dbObjParams.put("firstIndex", indexStart);

		int indexEnd = 10;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
			indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
			indexEnd = indexStart + ( indexEnd - 1 );
		}
		dbObjParams.put("lastIndex", indexEnd);

		int draw = 1;
		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
			draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
		}

		// 분석결과 검색
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		String userTeam = ObjectUtils.toString(session.getAttribute("userTeam")).trim();

		// 결과객체 생성
		ArrayList<HashMap<String,Object>> fprList = new ArrayList<>();
		int totCnt = 0;

		// 요청 타입
		String analysisType = ObjectUtils.toString(params.get("searchAnalysisType")).trim();
		if( !StringUtils.isEmpty(analysisType)){

			if( !"-".equals(analysisType))
			{
				dbObjParams.put("searchAnalysisType", analysisType);
			}

		}

		// 분석 타입
		String fortifyType = ObjectUtils.toString(params.get("searchFortifyType")).trim();
		if( !StringUtils.isEmpty(fortifyType)){
			if( !"-".equals(fortifyType))
			{
				dbObjParams.put("searchFortifyType", fortifyType);
			}
		}

		// 분석 제목
		String title = ObjectUtils.toString(params.get("searchTitle")).trim();
		if( !StringUtils.isEmpty(title)){
			dbObjParams.put("searchTitle", title);
		}

		// FortifyID
		String fortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim();
		if( !StringUtils.isEmpty(fortifyID)){
			dbObjParams.put("searchFortifyID", fortifyID);
		}

		// 사용자이름
		String userName = ObjectUtils.toString(params.get("searchUserName")).trim();
		if( !StringUtils.isEmpty(userName)){
			dbObjParams.put("searchUserName", userName);
		}

		// 상태
		String fprListSTATUS = ObjectUtils.toString(params.get("searchFprListSTATUS")).trim();
		if( !StringUtils.isEmpty(fprListSTATUS)){

			if( !"-".equals(fprListSTATUS))
			{
				dbObjParams.put("searchFprListSTATUS", fprListSTATUS);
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

		// 팀,업무
		String teamName = ObjectUtils.toString(params.get("searchTeamName")).trim();
		if( !StringUtils.isEmpty(teamName)){
			dbObjParams.put("searchTeamName", teamName);
		}

		// 파일명
		String fileName = ObjectUtils.toString(params.get("searchFileName")).trim();
		if( !StringUtils.isEmpty(fileName)){
			dbObjParams.put("searchFileName", fileName);
		}

		String PROJECT_ID = ObjectUtils.toString(params.get("searchProjectId")).trim();
		if( !StringUtils.isEmpty(PROJECT_ID)){
			if( !"-".equals(PROJECT_ID))
			{
				dbObjParams.put("PROJECT_ID", PROJECT_ID);
			}

		}

		//종료프로젝트 필터기능
		String endProject = ObjectUtils.toString(params.get("endProject")).trim();
		if(StringUtils.isEmpty(endProject)) {
			dbObjParams.put("endProject", endProject);
		}

		// 사용자
		if(userLevel.equals("0")){
			dbObjParams.put("U_ID", UID);

			String isSupress = ObjectUtils.toString(params.get("isSupress")).trim();
			if( !StringUtils.isEmpty(isSupress)){
				dbObjParams.put("isSupress", isSupress);

				dbObjParams.remove("sdate");
				dbObjParams.remove("edate");


			}

			totCnt = analysisResultsService.selectFprListCnt(dbObjParams);
			fprList = analysisResultsService.selectFprList(dbObjParams);
			for(HashMap<String, Object> fprListMap : fprList){
				fprListMap.put("FL_STATUS", ObjectUtils.toString(fprListMap.get("FL_STATUS")).trim());
			}

		}
		// 관리자
		else if(userLevel.equals("1")){

			dbObjParams.put("U_ID", UID);

			String isSupress = ObjectUtils.toString(params.get("isSupress")).trim();
			if( !StringUtils.isEmpty(isSupress)){
				dbObjParams.put("isSupress", isSupress);

				dbObjParams.remove("sdate");
				dbObjParams.remove("edate");

				//logger.info("=====> isSupress : " + isSupress);
			}
			totCnt = analysisResultsService.selectALLFprListCnt(dbObjParams);
			fprList = analysisResultsService.selectALLFprList(dbObjParams);
			for(HashMap<String, Object> fprListMap : fprList){
				fprListMap.put("FL_STATUS", ObjectUtils.toString(fprListMap.get("FL_STATUS")).trim());
			}

		}
		// 팀관리자
		else if(userLevel.equals("2")) {

			dbObjParams.put("U_ID", UID);

			String isSupress = ObjectUtils.toString(params.get("isSupress")).trim();
			if( !StringUtils.isEmpty(isSupress)){
				dbObjParams.put("isSupress", isSupress);
				dbObjParams.remove("sdate");
				dbObjParams.remove("edate");
			}

			// 팀관리자 부서 정보 추가
			dbObjParams.put("userTeam",userTeam);
			totCnt = analysisResultsService.selectLeaderFprListCnt(dbObjParams);
			fprList = analysisResultsService.selectLeaderFprList(dbObjParams);
			for(HashMap<String, Object> fprListMap : fprList){
				fprListMap.put("FL_STATUS", ObjectUtils.toString(fprListMap.get("FL_STATUS")).trim());
			}

		}

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",fprList);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisResult/XlsxDownload", method = RequestMethod.GET)
	public void analysisResultXlsxDownload(HttpServletRequest req, HttpServletResponse res,@RequestParam HashMap<String, Object> params) throws IOException {



		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return ;
		}

		// DB접근 객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<>();

		// 1 ~ MAX_VALUE 값 조회
		int indexStart = 1;
		dbObjParams.put("firstIndex", indexStart);

		int indexEnd = Integer.MAX_VALUE;;
		dbObjParams.put("lastIndex", indexEnd);


		// 분석결과 검색
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();
		String userTeam = ObjectUtils.toString(session.getAttribute("userTeam")).trim();

		// 결과객체 생성
		ArrayList<HashMap<String,Object>> fprList = new ArrayList<>();

		// 요청 타입
		String analysisType = ObjectUtils.toString(params.get("searchAnalysisType")).trim();
		if( !StringUtils.isEmpty(analysisType)){

			if( !"-".equals(analysisType))
			{
				dbObjParams.put("searchAnalysisType", analysisType);
			}

		}

		// 분석 타입
		String fortifyType = ObjectUtils.toString(params.get("searchFortifyType")).trim();
		if( !StringUtils.isEmpty(fortifyType)){
			if( !"-".equals(fortifyType))
			{
				dbObjParams.put("searchFortifyType", fortifyType);
			}
		}

		// 분석 제목
		String title = ObjectUtils.toString(params.get("searchTitle")).trim();
		if( !StringUtils.isEmpty(title)){
			dbObjParams.put("searchTitle", title);
		}

		// FortifyID
		String fortifyID = ObjectUtils.toString(params.get("searchFortifyID")).trim();
		if( !StringUtils.isEmpty(fortifyID)){
			dbObjParams.put("searchFortifyID", fortifyID);
		}

		// 사용자이름
		String userName = ObjectUtils.toString(params.get("searchUserName")).trim();
		if( !StringUtils.isEmpty(userName)){
			dbObjParams.put("searchUserName", userName);
		}

		// 상태
		String fprListSTATUS = ObjectUtils.toString(params.get("searchFprListSTATUS")).trim();
		if( !StringUtils.isEmpty(fprListSTATUS)){

			if( !"-".equals(fprListSTATUS))
			{
				dbObjParams.put("searchFprListSTATUS", fprListSTATUS);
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

		// 팀,업무
		String teamName = ObjectUtils.toString(params.get("searchTeamName")).trim();
		if( !StringUtils.isEmpty(teamName)){
			dbObjParams.put("searchTeamName", teamName);
		}

		String PROJECT_ID = ObjectUtils.toString(params.get("searchProjectId")).trim();
		if( !StringUtils.isEmpty(PROJECT_ID)){
			if( !"-".equals(PROJECT_ID))
			{
				dbObjParams.put("PROJECT_ID", PROJECT_ID);
			}

		}

		//종료프로젝트 필터기능
		String endProject = ObjectUtils.toString(params.get("endProject")).trim();
		if(StringUtils.isEmpty(endProject)) {
			dbObjParams.put("endProject", endProject);
		}

		// 사용자
		if(userLevel.equals("0")){
			dbObjParams.put("U_ID", UID);

			String isSupress = ObjectUtils.toString(params.get("isSupress")).trim();
			if( !StringUtils.isEmpty(isSupress)){
				dbObjParams.put("isSupress", isSupress);

				dbObjParams.remove("sdate");
				dbObjParams.remove("edate");


			}

			fprList = analysisResultsService.selectFprList(dbObjParams);
			for(HashMap<String, Object> fprListMap : fprList){
				fprListMap.put("FL_STATUS", ObjectUtils.toString(fprListMap.get("FL_STATUS")).trim());
			}

		}
		// 관리자
		else if(userLevel.equals("1")){

			dbObjParams.put("U_ID", UID);

			String isSupress = ObjectUtils.toString(params.get("isSupress")).trim();
			if( !StringUtils.isEmpty(isSupress)){
				dbObjParams.put("isSupress", isSupress);

				dbObjParams.remove("sdate");
				dbObjParams.remove("edate");

			}

			fprList = analysisResultsService.selectALLFprList(dbObjParams);
			for(HashMap<String, Object> fprListMap : fprList){
				fprListMap.put("FL_STATUS", ObjectUtils.toString(fprListMap.get("FL_STATUS")).trim());
			}

		}
		// 팀관리자
		else if(userLevel.equals("2")) {

			dbObjParams.put("U_ID", UID);

			String isSupress = ObjectUtils.toString(params.get("isSupress")).trim();
			if( !StringUtils.isEmpty(isSupress)){
				dbObjParams.put("isSupress", isSupress);
				dbObjParams.remove("sdate");
				dbObjParams.remove("edate");
			}

			// 팀관리자 부서 정보 추가
			dbObjParams.put("userTeam",userTeam);
			fprList = analysisResultsService.selectLeaderFprList(dbObjParams);
			for(HashMap<String, Object> fprListMap : fprList){
				fprListMap.put("FL_STATUS", ObjectUtils.toString(fprListMap.get("FL_STATUS")).trim());
			}

		}

		// SXSSFWorkBook 생성
		SXSSFWorkbook workbook = new SXSSFWorkbook();

		// 폰트설정
		Font font = workbook.createFont();
		font.setFontHeightInPoints((short)10);

		// 셀스타일 설정
		CellStyle cellStyle = workbook.createCellStyle();
		cellStyle.setWrapText(true); //자동줄바꿈
		cellStyle.setAlignment(CellStyle.ALIGN_CENTER); //셀의 텍스트 가운데정렬
		cellStyle.setVerticalAlignment(CellStyle.VERTICAL_CENTER); //셀의 텍스트 가운데정렬
		cellStyle.setFont(font);

		// 시트생성
		SXSSFSheet sheet = (SXSSFSheet) workbook.createSheet("sheet1");
		sheet.setRandomAccessWindowSize(SXSSFWorkbook.DEFAULT_WINDOW_SIZE);

		// 행,렬,번호 생성
		Row row = null;
		Cell cell = null;
		int rowNum = 0;

		// 내용 생성(출력 row)
		row = sheet.createRow(rowNum++);

		// 내용 생성(출력 cell)
		row.createCell(0).setCellValue("상태");
		row.createCell(1).setCellValue("요청타입");
		row.createCell(2).setCellValue("분석타입");
		row.createCell(3).setCellValue("프로젝트명");
		row.createCell(4).setCellValue("부서");
		row.createCell(5).setCellValue("이름");
		row.createCell(6).setCellValue("분석제목");
		row.createCell(7).setCellValue("분석일자");
		row.createCell(8).setCellValue("분석시간");
		row.createCell(9).setCellValue("Critical");
		row.createCell(10).setCellValue("High");
		row.createCell(11).setCellValue("파일 수");
		row.createCell(12).setCellValue("LOC");

		// 내용 생성(출력 본문)
		for (int i = 0 ; i < fprList.size() ; i++) {

			String FL_STATUS = ObjectUtils.toString(fprList.get(i).get("FL_STATUS")).trim();

			if (FL_STATUS.equals("00")) {
				FL_STATUS = "분석가능 여부 확인";
			} else if (FL_STATUS.equals("21")) {
				FL_STATUS = "압축파일 에러";
			} else if (FL_STATUS.equals("22")) {
				FL_STATUS = "분석가능 파일없음";
			} else if (FL_STATUS.equals("23")) {
				FL_STATUS = "소스파일 HashCode 다름";
			} else if (FL_STATUS.equals("30")) {
				FL_STATUS = "빌드 요청";
			} else if (FL_STATUS.equals("32")) {
				FL_STATUS = "빌드 중";
			} else if (FL_STATUS.equals("41")) {
				FL_STATUS = "컴파일 실패";
			} else if (FL_STATUS.equals("50")) {
				FL_STATUS = "분석요청";
			} else if (FL_STATUS.equals("52")) {
				FL_STATUS = "분석 중";
			} else if (FL_STATUS.equals("60")) {
				FL_STATUS = "분석결과 변환 중";
			} else if (FL_STATUS.equals("61")) {
				FL_STATUS = "분석 완료";
			} else if (FL_STATUS.equals("70")) {
				FL_STATUS = "분석 실패";
			} else if (FL_STATUS.equals("71")) {
				FL_STATUS = "분석결과 변환 실패";
			}

			String FL_ANALYSISTYPE = ObjectUtils.toString(fprList.get(i).get("FL_ANALYSISTYPE")).trim();

			if (FL_ANALYSISTYPE.equals("0")) {
				FL_ANALYSISTYPE = "WEB";
			} else if (FL_ANALYSISTYPE.equals("1")) {
				FL_ANALYSISTYPE = "Eclipse";
			} else if (FL_ANALYSISTYPE.equals("2")) {
				FL_ANALYSISTYPE = "Android";
			} else if (FL_ANALYSISTYPE.equals("3")) {
				FL_ANALYSISTYPE = "C PlugIn";
			} else if (FL_ANALYSISTYPE.equals("4")) {
				FL_ANALYSISTYPE = "XCode";
			} else if (FL_ANALYSISTYPE.equals("5")) {
				FL_ANALYSISTYPE = "BATCH";
			} else if (FL_ANALYSISTYPE.equals("6")) {
				FL_ANALYSISTYPE = "CICD";
			}

			String BUILDTYPE = ObjectUtils.toString(fprList.get(i).get("BUILDTYPE")).trim();

			if (BUILDTYPE.equals("0")) {
				BUILDTYPE = "일반";
			} else if (BUILDTYPE.equals("1")) {
				BUILDTYPE = "전수";
			} else if (BUILDTYPE.equals("2")) {
				BUILDTYPE = "긴급";
			}

			String PROJECT_NAME = ObjectUtils.toString(fprList.get(i).get("PROJECT_NAME")).trim();
			String TEAM = ObjectUtils.toString(fprList.get(i).get("TEAM")).trim();
			String NAME = ObjectUtils.toString(fprList.get(i).get("NAME")).trim();
			String TITLE = ObjectUtils.toString(fprList.get(i).get("TITLE")).trim();
			String FL_STIME = ObjectUtils.toString(fprList.get(i).get("FL_STIME")).trim();
			String FL_LAPTIME = ObjectUtils.toString(fprList.get(i).get("FL_LAPTIME")).trim();
			String FL_CRITICALCNT = ObjectUtils.toString(fprList.get(i).get("FL_CRITICALCNT")).trim();
			String FL_HIGHCNT = ObjectUtils.toString(fprList.get(i).get("FL_HIGHCNT")).trim();
			String FL_NFILE = ObjectUtils.toString(fprList.get(i).get("FL_NFILE")).trim();
			String FL_LOC = ObjectUtils.toString(fprList.get(i).get("FL_LOC")).trim();

			row = sheet.createRow(rowNum++);

			row.createCell(0).setCellValue(FL_STATUS);
			row.createCell(1).setCellValue(FL_ANALYSISTYPE);
			row.createCell(2).setCellValue(BUILDTYPE);
			row.createCell(3).setCellValue(PROJECT_NAME);
			row.createCell(4).setCellValue(TEAM);
			row.createCell(5).setCellValue(NAME);
			row.createCell(6).setCellValue(TITLE);
			row.createCell(7).setCellValue(FL_STIME);
			row.createCell(8).setCellValue(FL_LAPTIME);
			row.createCell(9).setCellValue(FL_CRITICALCNT);
			row.createCell(10).setCellValue(FL_HIGHCNT);
			row.createCell(11).setCellValue(FL_NFILE);
			row.createCell(12).setCellValue(FL_LOC);

		}

		sheet.setColumnWidth(0,3000 );
		sheet.setColumnWidth(1,2000 );
		sheet.setColumnWidth(2,4000 );
		sheet.setColumnWidth(3,14000 );
		sheet.setColumnWidth(4,10000 );
		sheet.setColumnWidth(5,6000 );
		sheet.setColumnWidth(6,19000 );
		sheet.setColumnWidth(7,6000 );
		sheet.setColumnWidth(8,5000 );
		sheet.setColumnWidth(9,4000 );
		sheet.setColumnWidth(10,4000 );
		sheet.setColumnWidth(11,4000 );
		sheet.setColumnWidth(12,4000 );

		// 파일생성 (컨텐츠 타입과 파일명 지정)
		res.setContentType("ms-vnd/excel");
		res.setHeader("Content-Disposition","attachment;filename=AnalysisResultList.xlsx");

		// 파일생성 (엑셀 파일 생성)
		workbook.write(res.getOutputStream());
		workbook.close();

	}



}
