package kr.co.tobenix.secureboard.web;

import java.io.IOException;
import java.security.InvalidKeyException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import kr.co.tobenix.crypto.cipher.ARIACipher;
import kr.co.tobenix.secureboard.service.AnalysisSuppressSettingService;
import kr.co.tobenix.secureboard.service.BypassSettingsService;
import kr.co.tobenix.secureboard.service.impl.AnalysisSuppressSettingServiceImpl;
import kr.co.tobenix.secureboard.util.CommonUtils;

import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;

/**
 * @Description	시큐어보드 > 분석결과 조회(사용자, 관리자)
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class BypassSettingsController {
	
	private final static Logger logger = Logger.getLogger(BypassSettingsController.class);
	
	@Resource(name="bypassSettingsService")
	private BypassSettingsService bypassSettingsService;
    @Autowired
    private AnalysisSuppressSettingService analysisSuppressSettingService;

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
	
	@RequestMapping(value="/BypassSettings")
	public String BypassSettings(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){
		
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }

		String page = CommonUtils.getPage(req, "BypassSettings");
		return page;
	}
	
	@ResponseBody
	@RequestMapping(value="/BypassSettings/ShowApiFileList", method=RequestMethod.POST)
	public JSONObject ShowApiFileList(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }
	
		//	HISTORY ID
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		
		String HISTORY_NO = ObjectUtils.toString(params.get("historyID")).trim();

		dbObjParams.put("HISTORY_NO", HISTORY_NO);
		
		ArrayList<HashMap<String, Object>> ShowApiFileList = bypassSettingsService.selectShowApiFileList(dbObjParams);
		String jArr = JSONArray.toJSONString(ShowApiFileList) ;
		
		JSONObject jObj = new JSONObject();
		jObj.put("result", jArr);
		return jObj;
	}
	
	@ResponseBody
	@RequestMapping(value="/BypassSettings/saveBypass", method=RequestMethod.POST)
	public JSONObject saveBypass(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }


		//	U_ID
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
	
		//	HISTORY ID
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		
		String BYPASS_YN = ObjectUtils.toString(params.get("BYPASS_YN")).trim();
		String CSR_NO = ObjectUtils.toString(params.get("CSR_NO")).trim();
		String REQUEST_DATE = ObjectUtils.toString(params.get("REQUEST_DATE")).trim();
		String HISTORY_NO = ObjectUtils.toString(params.get("HISTORY_NO")).trim();

		dbObjParams.put("BYPASS_YN", BYPASS_YN);
		dbObjParams.put("CSR_NO", CSR_NO);
		dbObjParams.put("REQUEST_DATE", REQUEST_DATE);
		dbObjParams.put("HISTORY_NO", HISTORY_NO);
		
		bypassSettingsService.updateSaveBypass(dbObjParams);
		//String jArr = JSONArray.toJSONString(SaveBypass) ;


		// log insert

		dbObjParams.put("U_ID", UID);

		bypassSettingsService.insertBypassHistory(dbObjParams);
		
		JSONObject jObj = new JSONObject();
		//jObj.put("result", jArr);
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/BypassSettings/historyBypass", method=RequestMethod.POST)
	public JSONObject historyBypass(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){


		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }


		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		String CSR_NO = ObjectUtils.toString(params.get("CSR_NO")).trim();
		if(StringUtils.isEmpty(CSR_NO)){ return null; }

		dbObjParams.put("CSR_NO", CSR_NO);


		ArrayList<HashMap<String, Object>> HistoryList = null;

		HistoryList = bypassSettingsService.selectBypassHistory(dbObjParams);

		String jArr = JSONArray.toJSONString(HistoryList) ;


		JSONObject jObj = new JSONObject();
		jObj.put("result", jArr);

		return jObj;

	}

	@RequestMapping(value="/ShowFileList/{csrNo}")
	public String ShowGuestFileList(
			HttpServletRequest req, HttpServletResponse res, @PathVariable("csrNo") String csrNo
			, Model model){

		model.addAttribute("csrNo", csrNo);

		return "/user/ShowFileList";
	}

	@ResponseBody
	@RequestMapping(value="/ShowFileList/list", method=RequestMethod.POST)
	public JSONObject ShowGuestFileListAll(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		String csrNo = ObjectUtils.toString(params.get("csrNo")).trim();
		if(StringUtils.isEmpty(csrNo)){ return null; }

		dbObjParams.put("csrNo", csrNo);


		ArrayList<HashMap<String, Object>> HistoryList = null;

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


		HistoryList = bypassSettingsService.selectShowFileList(dbObjParams);
		int totCnt = bypassSettingsService.selectShowFileListCnt(dbObjParams);

		JSONObject jObj = new JSONObject();
		jObj.put("data", HistoryList);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("draw",draw);

		return jObj;

	}
	
	/*
	 * 2022-09-15
	 * ShowFileList changeBypass 로직 추가
	 * */
	@ResponseBody
	@RequestMapping(value="/ShowFileList/changeBypass", method=RequestMethod.POST)
	public JSONObject changeBypass(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){

		JSONObject jObj = new JSONObject();

		//로그인검증

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){

			jObj.put("msg", "로그관리를 위해 로그인이 필요합니다. SecureBoard 로그인 후 요청해 주십시오.");

			return jObj;

		}



		//U_ID
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		//암호검증
		String CSR_NO = ObjectUtils.toString(params.get("csrNo")).trim(); 		//csrNo
		String password = ObjectUtils.toString(params.get("password")).trim();	//입력한passowrd

		//메시지
		String msg = "";


		if(isCurrectPassword(CSR_NO,password)) {

			System.out.println("-----correct password-----");
			msg = "정상적으로 변경되었습니다.";

			//changeBypass로직
			HashMap<String,Object> dbObjParams = new HashMap<String,Object>();
			//HISTORY ID
			dbObjParams.clear();


			String BYPASS_YN = "Y";
			String REQUEST_DATE = CommonUtils.getNowTimeStamp();
			String HISTORY_NO = bypassSettingsService.selectMaxHistoryNo(CSR_NO);

			dbObjParams.put("BYPASS_YN", BYPASS_YN);
			dbObjParams.put("CSR_NO", CSR_NO);
			dbObjParams.put("REQUEST_DATE", REQUEST_DATE);
			dbObjParams.put("HISTORY_NO", HISTORY_NO);

			bypassSettingsService.updateSaveBypass(dbObjParams);

			// log insert

			dbObjParams.put("U_ID", UID);

			bypassSettingsService.insertBypassHistory(dbObjParams);

		}else {

			System.out.println("-----incorrect password-----");
			msg = "암호가 일치하지않습니다. 관리자에게 문의해주십시오.";

		}



		jObj.put("msg", msg);

		return jObj;
	}

	private boolean isCurrectPassword(String CSR_NO, String password) {

		LocalDateTime now = LocalDateTime.now();

		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH");
		String formattedDateTime = now.format(formatter);
		String firstHash = DigestUtils.sha256Hex(CSR_NO+formattedDateTime);
		String hashKey = DigestUtils.sha256Hex(firstHash);
		String SCMS_KEY = "";
		for(int i = 1 ; i<9;i++){
			SCMS_KEY += hashKey.charAt(i * 7);
		}
		System.out.println("SCMS_KEY : "+SCMS_KEY);
		if(SCMS_KEY.equalsIgnoreCase(password)){
			return true;
		}

		for (int i = 1; i <= 4; i++) {
			SCMS_KEY = "";
			LocalDateTime previousTime = now.minusHours(i);
			formattedDateTime = previousTime.format(formatter);
			firstHash = DigestUtils.sha256Hex(CSR_NO+formattedDateTime);
			hashKey = DigestUtils.sha256Hex(firstHash);
			for(int j = 1 ; j<9;j++){
				SCMS_KEY += hashKey.charAt(j * 7);
			}
			System.out.println(i+" SCMS_KEY : "+SCMS_KEY);
			if(SCMS_KEY.equalsIgnoreCase(password)){
				return true;
			}
		}

		return false;

	}
	
	@RequestMapping(value="/ShowFileList/ecxcel/{csrNo}")
	public void ShowGuestFileListExcel(
			HttpServletRequest req, HttpServletResponse res, @PathVariable("csrNo") String csrNo
			, HttpServletResponse response) throws IOException {

		//0.DB에 접근할 HashMap생성
		HashMap<String,Object> dbObjparams = new HashMap<String,Object>();

		//1.HashMap에 csrNO 삽입
		dbObjparams.put("csrNo",csrNo);

		//2.API히스토리 불러오기
		ArrayList<HashMap<String,Object>> HistoryList = null;

		dbObjparams.put("firstIndex", 1);
		dbObjparams.put("lastIndex", Integer.MAX_VALUE);
		HistoryList = bypassSettingsService.selectShowFileList(dbObjparams);

		//3.SXSSFWorkBook 생성 (기존 : XSSFWorkbook )
		SXSSFWorkbook workbook = new SXSSFWorkbook();

		//4.폰트설정
		Font font = workbook.createFont();
		font.setFontHeightInPoints((short)10);

		//5.cellStyle 설정
		CellStyle cellStyle = workbook.createCellStyle();
		cellStyle.setWrapText(true); //자동줄바꿈
		cellStyle.setAlignment(CellStyle.ALIGN_CENTER); //셀의 텍스트 가운데정렬
		cellStyle.setVerticalAlignment(CellStyle.VERTICAL_CENTER); //셀의 텍스트 가운데정렬
		cellStyle.setFont(font);

		//6.sheet생성
		SXSSFSheet sheet = (SXSSFSheet) workbook.createSheet("sheet1");
		sheet.setRandomAccessWindowSize(SXSSFWorkbook.DEFAULT_WINDOW_SIZE);

		//7.row,cell,rowNum 설정
		Row row = null;
		Cell cell = null;
		int rowNum = 0;

		//8.내용생성

		//8-1.출력row생성
		row = sheet.createRow(rowNum++);

		//8-2.출력cell생성
		row.createCell(0).setCellValue("순번");
		row.createCell(1).setCellValue("파일명");
		row.createCell(2).setCellValue("파일경로");
		row.createCell(3).setCellValue("파일 해시코드");
		row.createCell(4).setCellValue("점검결과");

		//8-3.내용생성
		for (int i = 0 ; i < HistoryList.size() ; i++) {

			String ROWNUM = ObjectUtils.toString(HistoryList.get(i).get("ROWNUM"));
			String FILE_NAME = ObjectUtils.toString(HistoryList.get(i).get("FILE_NAME"));
			String SRC_DIR = ObjectUtils.toString(HistoryList.get(i).get("SRC_DIR"));
			String FILE_HASH = ObjectUtils.toString(HistoryList.get(i).get("FILE_HASH"));
			String FILE_DESC = ObjectUtils.toString(HistoryList.get(i).get("FILE_DESC"));

			row = sheet.createRow(rowNum++);

			row.createCell(0).setCellValue(i+1);
			row.createCell(1).setCellValue(FILE_NAME);
			row.createCell(2).setCellValue(SRC_DIR);
			row.createCell(3).setCellValue(FILE_HASH);

			String fileDesc = "점검 완료 파일입니다.";

			if( "E".equals(FILE_DESC))
			{
				fileDesc = "취약점이 존재합니다.";
			}
			else if( "N".equals(FILE_DESC))
			{
				fileDesc = "점검 내역이 없습니다.";
			}

			row.createCell(4).setCellValue(fileDesc);

		}


		sheet.setColumnWidth(0,3000 );
		sheet.setColumnWidth(1,6000 );
		sheet.setColumnWidth(2,10000 );
		sheet.setColumnWidth(3,20000 );
		sheet.setColumnWidth(4,6000 );

		//9.파일생성
		//9-1.컨텐츠 타입과 파일명 지정
		response.setContentType("ms-vnd/excel");
		response.setHeader("Content-Disposition","attachment;filename=RequestFileList.xlsx");

		//9-2.엑셀파일 생성
		workbook.write(response.getOutputStream());
		workbook.close();

	}

	@ResponseBody
	@RequestMapping(value="/BypassSettings/searchApiList",method = RequestMethod.POST)
	public JSONObject searchApiList(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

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

		// 분석결과 검색
		String csrNo = ObjectUtils.toString(params.get("searchCsrNo")).trim();
		if( !StringUtils.isEmpty(csrNo)){
			dbObjParams.put("searchCsrNo", csrNo);
		}

		String fileName = ObjectUtils.toString(params.get("searchFileName")).trim();
		if( !StringUtils.isEmpty(fileName)){
			dbObjParams.put("searchFileName", fileName);
		}

		String id = ObjectUtils.toString(params.get("searchId")).trim();
		if( !StringUtils.isEmpty(id)){
			dbObjParams.put("searchId", id);
		}

		String name = ObjectUtils.toString(params.get("searchName")).trim();
		if( !StringUtils.isEmpty(name)){
			dbObjParams.put("searchName", name);
		}

		String bypassYN = ObjectUtils.toString(params.get("searchBypassYN")).trim();
		if( !StringUtils.isEmpty(bypassYN)){
			if( !"-".equals(bypassYN))
			{
				dbObjParams.put("searchBypassYN", bypassYN);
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

		int totCnt = bypassSettingsService.selectApiListCnt(dbObjParams);
		ArrayList<HashMap<String, Object>> apiList = bypassSettingsService.selectApiList(dbObjParams);

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",apiList);

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/ShowFileList/selectResultDetail",method = RequestMethod.POST)
	public JSONObject selectResultDetail(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		String FILE_NAME = ObjectUtils.toString(params.get("fileName")).trim();
		String FILE_HASH = ObjectUtils.toString(params.get("fileHash")).trim();

		HashMap<String,Object> dbObjParams = new HashMap<>();
		dbObjParams.put("fileName",FILE_NAME);
		dbObjParams.put("fileHash",FILE_HASH);

		String FD_ID = bypassSettingsService.findFdIdByFileNameAndFileHash(dbObjParams);

		jObj.put("result",bypassSettingsService.selectResultDetail(FD_ID));
		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/ShowFileList/selectCodeDetail",method = RequestMethod.POST)
	public JSONObject selectCodeDetail(HttpServletRequest req,@RequestParam HashMap<String,Object> params){

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		String FD_ID = ObjectUtils.toString(params.get("IDX")).trim();

		jObj.put("code",analysisSuppressSettingService.selectCodeDetail(FD_ID));
		return jObj;

	}
	
}
