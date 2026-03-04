package kr.co.tobenix.secureboard.web;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.management.OperatingSystemMXBean;
import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.AnalysisRequestService;
import kr.co.tobenix.secureboard.service.StatusboardService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import kr.co.tobenix.secureboard.util.HttpClientUtil;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @Description	시큐어보드 > 상황판(사용자, 관리자)
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class StatusboardController {

	private final static Logger logger = Logger.getLogger(StatusboardController.class);
	
	@Resource(name="statusboardService")
	private StatusboardService statusboardService;

	@Autowired
	private AnalysisRequestService analysisRequestService;

	@RequestMapping(value="/Statusboard")
	public String Statusboard(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return "redirect:/j_spring_security_logout";
		}

		HttpSession session = req.getSession();
		String U_ID = ObjectUtils.toString(session.getAttribute("UID")).trim();




		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		String orderStr = ObjectUtils.toString(params.get("orderStr")).trim();
		String orderType = ObjectUtils.toString(params.get("orderType")).trim();

		if( orderStr.length() == 0){
			orderStr = "TERM";
		}

		dbObjParams.put("orderStr", orderStr);

		if( orderType.length() == 0){
			orderType = "ASC";
		}

		dbObjParams.put("orderType", orderType);




		int activeProjectCount = statusboardService.activeProjectCount();
		List<Map<String, Object>> projectList = statusboardService.projectList(dbObjParams);
		
		//List<Map<String, Object>> teamRequestCount = statusboardService.selectTeamRequestCount();

		model.addAttribute("activeProjectCount", activeProjectCount);
		model.addAttribute("projectList", projectList);
		model.addAttribute("orderStr", orderStr);
		model.addAttribute("orderType", orderType);

		//model.addAttribute("teamRequestCount", teamRequestCount);

		String page = CommonUtils.getPage(req, "Statusboard");
		return page;
	}

	@RequestMapping(value="/Statusboard/SystemUsage")
	@ResponseBody
	public JSONObject SystemUsage(){
		Map<String, Object> systemUsage = statusboardService.systemUsage();

		JSONObject jsonObject = new JSONObject();
		jsonObject.put("systemUsage", systemUsage);
		return jsonObject;
	}

	@RequestMapping(value="/Statusboard/ChartIndicator/{projectId}")
	@ResponseBody
	public JSONObject ChartIndicator(@PathVariable int projectId) {
		List<Map<String, Object>> chartIndicator = statusboardService.selectRequestAndRiskCount(projectId);
		List<Map<String, Object>> userRequestCount = statusboardService.selectUserRequestCount(projectId);
		List<Map<String, Object>> topWeakPosition = statusboardService.selectTopWeakPosition(projectId);
		List<Map<String, Object>> teamRequestCount = statusboardService.selectTeamRequestCount(projectId);
		List<Map<String, Object>> topNormalWeakPosition = statusboardService.selectNormalTopWeakPosition(projectId);

		JSONObject jsonObject = new JSONObject();
		jsonObject.put("chartIndicator", chartIndicator);
		jsonObject.put("userRequestCount", userRequestCount);
		jsonObject.put("topWeakPosition", topWeakPosition);
		jsonObject.put("teamRequestCount", teamRequestCount);
		jsonObject.put("topNormalWeakPosition", topNormalWeakPosition);

		return jsonObject;
	}

	@RequestMapping(value="/Statusboard/APIListTOP")
	@ResponseBody
	public JSONObject APIListTOP() {

		List<Map<String, Object>> APIList = statusboardService.selectAPIListTOP();

		String result = JSONArray.toJSONString(APIList);

		JSONObject jsonObject = new JSONObject();
		jsonObject.put("result", result);

		return jsonObject;
	}

	@RequestMapping(value="/Statusboard/APIList")
	public String APIList(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return "redirect:/j_spring_security_logout";
		}

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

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

		try
		{

			PaginationInfo paginationInfo = new PaginationInfo();
			paginationInfo.setCurrentPageNo(currentPageNo);
			paginationInfo.setRecordCountPerPage(defaultPageRows);
			paginationInfo.setPageSize(5);

			dbObjParams.clear();
			//	U_ID
			HttpSession session = req.getSession();
			String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
			String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

			//	요청 타입
			String searchAPIType = ObjectUtils.toString(params.get("searchAPIType")).trim();
			if( !StringUtils.isEmpty(searchAPIType)){
				dbObjParams.put("searchAPIType", searchAPIType);
				model.addAttribute("searchAPIType", searchAPIType);
			}

			// 호출 결과
			String searchResult = ObjectUtils.toString(params.get("searchResult")).trim();
			if( !StringUtils.isEmpty(searchResult)){
				dbObjParams.put("searchResult", searchResult);
				model.addAttribute("searchResult", searchResult);
			}

			//문서번호
			String searchCsrNo = ObjectUtils.toString(params.get("csrNo")).trim();
			if( !StringUtils.isEmpty(searchCsrNo)){
				dbObjParams.put("searchCsrNo", searchCsrNo);
				model.addAttribute("searchCsrNo", searchCsrNo);
			}
			//행번
			String searchUserId = ObjectUtils.toString(params.get("searchUserId")).trim();
			if( !StringUtils.isEmpty(searchUserId)){
				dbObjParams.put("searchUserId", searchUserId);
				model.addAttribute("searchUserId", searchUserId);
			}
			//이름
			String searchUserName = ObjectUtils.toString(params.get("searchUserName")).trim();
			if( !StringUtils.isEmpty(searchUserName)){
				dbObjParams.put("searchUserName", searchUserName);
				model.addAttribute("searchUserName", searchUserName);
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


			int totCnt = statusboardService.selectAPIListCnt(dbObjParams);
			paginationInfo.setTotalRecordCount(totCnt);
			int cntPerPage = paginationInfo.getRecordCountPerPage();
			int lastIndex = totCnt - (cntPerPage * (currentPageNo - 1));
			int firstIndex = lastIndex - cntPerPage + 1;
			if(firstIndex < 0){firstIndex = 1;}

			dbObjParams.put("firstIndex", ObjectUtils.toString(firstIndex).trim());
			dbObjParams.put("lastIndex", ObjectUtils.toString(lastIndex).trim());

			List<Map<String, Object>> APIList = statusboardService.selectAPIList(dbObjParams);


			model.addAttribute("defaultPageRows", defaultPageRows);
			model.addAttribute("paginationInfo", paginationInfo);
			model.addAttribute("APIList", APIList);

		}
		catch (Exception ex)
		{
			logger.error(ex.toString());
		}


		String page = CommonUtils.getPage(req, "APIList");
		return page;
	}

	private String getNowTimeStamp(Date d){
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		return ObjectUtils.toString(sdf.format(d));
	}

	private String getPreviousMonthTimeStamp(Date d){
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd 00:00:00");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		cal.add(Calendar.MONTH, -3);
		return ObjectUtils.toString(sdf.format(cal.getTime()));
	}


	/*
	* 전체통계그래프
	* */
	@ResponseBody
	@RequestMapping(value="/Statusboard/ChartIndicator/total",method= RequestMethod.GET)
	public JSONObject TotalChartIndicator(HttpServletRequest req) {
		//0.리턴객체생성
		JSONObject jsonObject = new JSONObject();

		//1.로그인 정합성 검사
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return null;
		}

		//2.리스트 가져오기
		List<Map<String, Object>> chartIndicator = statusboardService.selectTotalRequestAndRiskCount();
		List<Map<String, Object>> topWeakPosition = statusboardService.selectTotalTopWeakPosition();
		List<Map<String, Object>> topNormalWeakPosition = statusboardService.selectTotalNormalTopWeakPosition();

		//3.객체에 put
		jsonObject.put("chartIndicator", chartIndicator);
		jsonObject.put("topWeakPosition", topWeakPosition);
		jsonObject.put("topNormalWeakPosition", topNormalWeakPosition);

		//4.리턴
		return jsonObject;
	}

	/*
	* 두 서버에서 시스템 사용량 가져오기
	* */
	@ResponseBody
	@RequestMapping(value="/Statusboard/AllServerSystemUsage",method = RequestMethod.GET)
	public JSONObject allServerSystemUsage(){

		// 리턴 객체 생성
		JSONObject jObj = new JSONObject();

		// 서버리스트 조회
		List<String> serverIps = analysisRequestService.getSecureBoardIPList();

		// 결과를 저장할 HashMap
		HashMap<String, Object> result = new HashMap<>();

		// 두 서버 모두에게 전송
		for(String SecureBoardServerIP : serverIps){
			String systemUsageUrl = "http://" + SecureBoardServerIP + ":"+ PropVO.SECUREBOARD_MANAGEMENT_PORT +"/SecureBoard/Statusboard/SystemUsageCheck";

			HttpClientUtil hcu = new HttpClientUtil();

			HashMap<String,Object> params = new HashMap<>();

			JSONObject jsonObject = hcu.sendPost(systemUsageUrl,params);

			result.put(SecureBoardServerIP,jsonObject);
		}

		jObj.put("result",result);
		return jObj;
	}



	/*
	* 사용정보를 리턴하는 메소드
	* */
	@ResponseBody
	@RequestMapping(value="/Statusboard/SystemUsageCheck",method = RequestMethod.POST)
	public JSONObject systemUsageCheck(){
		OperatingSystemMXBean osBean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();

		// 리턴객체생성
		JSONObject jObj = new JSONObject();

		// CPU 사용량 (%)
		double cpuUsage = osBean.getSystemCpuLoad() * 100;
		jObj.put("cpuUsage",(int) cpuUsage);

		// 메모리 사용량 (GB)
		long memoryUsage = osBean.getTotalPhysicalMemorySize() - osBean.getFreePhysicalMemorySize();
		double memoryUsageGB = bytesToGB(memoryUsage);
		jObj.put("memoryUsageGB",(int)memoryUsageGB);

		// 전체 메모리 (GB)
		double totalMemoryGB = bytesToGB(osBean.getTotalPhysicalMemorySize());
		jObj.put("totalMemoryGB",(int)totalMemoryGB);

		// 사용 중인 디스크 용량 (GB)
		File file = new File("/App");
		long diskUsage = file.getTotalSpace() - file.getFreeSpace();
		double diskUsageGB = bytesToGB(diskUsage);
		jObj.put("diskUsageGB",(int)diskUsageGB);

		// 전체 디스크 용량 (GB)
		double totalDiskGB = bytesToGB(file.getTotalSpace());
		jObj.put("totalDiskGB",(int)totalDiskGB);

		return jObj;
	}

	private static double bytesToGB(long bytes) {
		return bytes / (1024.0 * 1024.0 * 1024.0);
	}

	private static String formatDecimal(double value) {
		DecimalFormat decimalFormat = new DecimalFormat("#.##");
		return decimalFormat.format(value);
	}
}
