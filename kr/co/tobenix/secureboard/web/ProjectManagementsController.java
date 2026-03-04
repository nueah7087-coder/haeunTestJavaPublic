package kr.co.tobenix.secureboard.web;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import kr.co.tobenix.secureboard.service.ProjectManagementsService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import kr.co.tobenix.secureboard.util.LogUtil;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * @Description 시큐어보드 > 프로젝트 관리(관리자, 팀관리자)
 * @author
 * @since 2019.09.27
 */
@Controller
public class ProjectManagementsController {

	private final static Logger logger = Logger.getLogger(ProjectManagementsController.class);

	@Resource(name = "projectManagementsService")
	private ProjectManagementsService projectManagementsService;

	@Autowired
	private LogUtil logUtil;

	@RequestMapping(value = "/ProjectManagements")
	public String ProjectManagementSettings(HttpServletRequest req, @RequestParam HashMap<String, Object> params,
											Model model) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return "redirect:/j_spring_security_logout";
		}

		String isSpecial = "N";

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		String searchProjectName = ObjectUtils.toString(params.get("searchProjectName")).trim();
		if( !StringUtils.isEmpty(searchProjectName)){
			dbObjParams.put("searchProjectName", searchProjectName);
			model.addAttribute("searchProjectName", searchProjectName);
		}

		String searchLeaderName = ObjectUtils.toString(params.get("searchLeaderName")).trim();
		if( !StringUtils.isEmpty(searchLeaderName)){
			dbObjParams.put("searchLeaderName", searchLeaderName);
			model.addAttribute("searchLeaderName", searchLeaderName);
		}

		String searchUserName = ObjectUtils.toString(params.get("searchUserName")).trim();
		if( !StringUtils.isEmpty(searchUserName)){
			dbObjParams.put("searchUserName", searchUserName);
			model.addAttribute("searchUserName", searchUserName);
		}

		String searchStartDate = ObjectUtils.toString(params.get("searchStartDate")).trim();
		if( !StringUtils.isEmpty(searchStartDate)){
			dbObjParams.put("searchStartDate", searchStartDate);
			model.addAttribute("searchStartDate", searchStartDate);
		}

		String searchEndDate = ObjectUtils.toString(params.get("searchEndDate")).trim();
		if( !StringUtils.isEmpty(searchEndDate)){
			dbObjParams.put("searchEndDate", searchEndDate);
			model.addAttribute("searchEndDate", searchEndDate);
		}
		/**
		 * @Description 검색조건이 없을경우 종료된프로젝트만 보이도록 수정
		 * @author 이환이
		 * @since 2022-09-03
		 */
		String endProject = ObjectUtils.toString(params.get("endProject")).trim();
		if(StringUtils.isEmpty(endProject)) {
			dbObjParams.put("endProject", endProject);
			model.addAttribute("endProject", endProject);
		}else {
			model.addAttribute("endProject", endProject);
		}




		//	사용자
		switch (userLevel) {
			case "2":
				dbObjParams.put("U_ID", UID);

				List<Map<String, Object>> projectLeader = projectManagementsService.selectSpecialUsers(dbObjParams);

				if( projectLeader.size() > 0)
					isSpecial = "Y";


				break;
		}

		try
		{
			ObjectMapper mapper = new ObjectMapper();
			List<Map<String, Object>> projectList = projectManagementsService.selectProjectListBySort(dbObjParams);
			List<Map<String, Object>> viewProjectList = projectManagementsService.selectViewProjectMember(new HashMap<String, Object>());



			try {
				model.addAttribute("projectList", projectList);
				model.addAttribute("viewProjectList", viewProjectList);
				model.addAttribute("jsonViewProjectList", mapper.writeValueAsString(viewProjectList));

				model.addAttribute("isSpecial", isSpecial);
			} catch (JsonProcessingException e) {
				System.out.println(e.toString());
				e.printStackTrace();
			}
		}
		catch (Exception ex)
		{
			System.out.println(ex.toString());
		}

		String page = CommonUtils.getPage(req, "ProjectManagements");
		return page;
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/showProjectMemberList", method = RequestMethod.GET)
	public JSONObject showMemberList(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return null;
		}

		String role = ObjectUtils.toString(params.get("role")).trim();
		String name = ObjectUtils.toString(params.get("name")).trim();
		Map<String, Object> dbObjParams = new HashMap<>();

		int currentPageNo = 1;
		if (!StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())) {
			currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
		}
		PaginationInfo paginationInfo = new PaginationInfo();
		paginationInfo.setCurrentPageNo(currentPageNo);
		paginationInfo.setRecordCountPerPage(10);
		paginationInfo.setPageSize(10);

		dbObjParams.put("role", role.equals("leader") ? 2 : 0);
		dbObjParams.put("name", name);

		int totCnt = projectManagementsService.selectProjectMemberListCnt(dbObjParams);
		paginationInfo.setTotalRecordCount(totCnt);
		int cntPerPage = paginationInfo.getRecordCountPerPage();
		int firstIndex = cntPerPage * (currentPageNo - 1);
		// int lastIndex = totCnt - (cntPerPage * (currentPageNo - 1));
		// int firstIndex = lastIndex - cntPerPage + 1;
		// if(firstIndex < 0) { firstIndex = 1; }

		dbObjParams.put("firstIndex", firstIndex);
		dbObjParams.put("pageSize", cntPerPage);
		List<Map<String, Object>> memberList = projectManagementsService.selectProjectMemberList(dbObjParams);

		String jArr = JSONArray.toJSONString(memberList);
		JSONObject jObj = new JSONObject();
		jObj.put("result", jArr);
		jObj.put("paginationInfo", paginationInfo);
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/insertProject", method = RequestMethod.POST)
	public String insertProject(HttpServletRequest req, @RequestBody Map<String, String> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}
		/**
		 * @Description 동일명 프로젝트 생성 차단
		 * @author 이환이
		 * @since 2022-11-15
		 */

		// 0.param에서 projectName Get
		String projectName = ObjectUtils.toString(param.get("projectName")).trim();

		// 1.현재 모든 프로젝트 리스트를 가져온다.
		List<String> allProjectNameList = projectManagementsService.selectAllProjectName();

		// 2.해당 리스트에 projectName이 있는지 검증.
		boolean isExist = false;
		Stream<String> projectNameStream = allProjectNameList.stream();
		long count = projectNameStream.filter( name -> projectName.equals(name)).count();

		// 3.중복값이 있다면 exist 리턴
		if(count > 0) {
			return "exist";
		}

		try {
			projectManagementsService.insertProject(param);
			projectManagementsService.insertAnalysisConfigure(param);

			// 특정권한 팀리더가 등록한 프로젝트인경우
			// 특정권한 팀리더를 프로젝트 담당자로 지정 한다.
			String isSpecial = ObjectUtils.toString(param.get("isSpecial")).trim();

			if( "Y".equals(isSpecial))
			{
				HttpSession session = req.getSession();
				String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

				Map<String, Object> maxInfo = projectManagementsService.selectMaxID();

				String PROJECT_ID = ObjectUtils.toString(maxInfo.get("PROJECT_ID")).trim();

				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

				dbObjParams.put("projectId", PROJECT_ID);
				dbObjParams.put("role", "leader");
				dbObjParams.put("uId", UID);

				projectManagementsService.insertProjectMember(dbObjParams);

			}

			//프로젝트 생성시, 로그 생성
			HttpSession session = req.getSession();
			String TYPE = "PROJECT";
			String UID = ObjectUtils.toString(session.getAttribute("UID"));
			String TARGETUID = "";
			String CONTENT = "프로젝트 생성 : " + param.toString();
			String IP = req.getRemoteAddr();
			logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);


			return "success";
		} catch (Exception ex) {
			logger.error(ex.getMessage());
		}
		return "fail";
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/updateProject", method = RequestMethod.POST)
	public String updateProject(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		try {
			projectManagementsService.updateProject(param);

			//프로젝트 생성시, 로그 생성
			HttpSession session = req.getSession();
			String TYPE = "PROJECT";
			String UID = ObjectUtils.toString(session.getAttribute("UID"));
			String TARGETUID = "";
			String CONTENT = "프로젝트 정보 변경 : " + param.toString();
			String IP = req.getRemoteAddr();
			logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);

			return "success";
		} catch (Exception ex) {
			logger.error(ex.getMessage());
		}
		return "fail";
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/deleteProject", method = RequestMethod.POST)
	public String deleteProject(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		try {
			projectManagementsService.deleteAnalysisConfigure(param);
			projectManagementsService.deleteProjectMemberAll(param);
			projectManagementsService.deleteProject(param);

			//프로젝트 삭제시, 로그 생성
			HttpSession session = req.getSession();
			String TYPE = "PROJECT";
			String UID = ObjectUtils.toString(session.getAttribute("UID"));
			String TARGETUID = "";
			String CONTENT = "프로젝트 삭제 : " + param.toString();
			String IP = req.getRemoteAddr();
			logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);

			return "success";
		} catch (Exception ex) {
			logger.error(ex.getMessage());
		}
		return "fail";
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/insertProjectMember", method = RequestMethod.POST)
	public JSONObject insertProjectMember(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		try {


			String projectId = ObjectUtils.toString(param.get("projectId")).trim();
			String role = ObjectUtils.toString(param.get("role")).trim();

			List<Map<String, String>> delList = (List<Map<String, String>>) param.get("delList");
			List<Map<String, String>> addList = (List<Map<String, String>>) param.get("addList");

			if(delList.size() > 0) {

				for(int i = 0 ; i < delList.size() ; i++ )
				{
					Map<String,Object> dbParam = new HashMap<>();

					dbParam.put("projectId",projectId);
					dbParam.put("id",delList.get(i).get("id"));

					projectManagementsService.deleteProjectMemberRole(dbParam);
				}

			}


			if(addList.size() > 0) {
				projectManagementsService.insertProjectMemberAll(param);
			}

		} catch (Exception ex) {
			logger.error(ex.getMessage());
		}

		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/updateProjectMember", method = RequestMethod.POST)
	public String updateProjectMember(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		try {
			projectManagementsService.updateProjectMember(param);
			return "success";
		} catch (Exception ex) {
			logger.error(ex.getMessage());
		}
		return "fail";
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/deleteProjectMember", method = RequestMethod.POST)
	public String deleteProjectMember(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		try {
			projectManagementsService.deleteProjectMember(param);
			return "success";
		} catch (Exception ex) {
			logger.error(ex.getMessage());
		}
		return "fail";
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/users", method = RequestMethod.POST)
	public JSONObject selectUsers(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return null;
		}

		String projectId = ObjectUtils.toString(params.get("projectId")).trim();
		String role = ObjectUtils.toString(params.get("role")).trim();
		String name = ObjectUtils.toString(params.get("name")).trim();
		String id = ObjectUtils.toString(params.get("id")).trim();
		String team = ObjectUtils.toString(params.get("team")).trim();

		Map<String, Object> dbObjParams = new HashMap<>();
		dbObjParams.put("projectId", projectId);
		dbObjParams.put("role", role);
		dbObjParams.put("name", name);
		dbObjParams.put("id", id);
		dbObjParams.put("team", team);
		List<Map<String, Object>> users = projectManagementsService.selectUsers(dbObjParams);

		JSONObject jObj = new JSONObject();
		String result = JSONArray.toJSONString(users);
		jObj.put("result", result);

		logger.info("All User:" + result);

		/**
		 * @Description 개발자 검색기능 추가
		 * @author 이환이
		 * @when 2022-09-27
		 */

		List<Map<String, Object>> developers = projectManagementsService.selectDeveloper(dbObjParams);
		String resultDeveloper = JSONArray.toJSONString(developers);
		jObj.put("resultDeveloper", resultDeveloper);


		/**
		 * @Description 개발자 검색기능 추가 END
		 * @author 이환이
		 * @when 2022-09-27
		 */
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/projectusers", method = RequestMethod.POST)
	public JSONObject selectProjectUsers(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return null;
		}

		String projectId = ObjectUtils.toString(params.get("projectId")).trim();
		String role = ObjectUtils.toString(params.get("role")).trim();

		Map<String, Object> dbObjParams = new HashMap<>();
		dbObjParams.put("projectId", projectId);
		dbObjParams.put("role", role);
		List<Map<String, Object>> users = projectManagementsService.selectProjectUsers(dbObjParams);

		JSONObject jObj = new JSONObject();
		String result = JSONArray.toJSONString(users);
		jObj.put("result", result);

		logger.info("Project User:" + result);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/info", method = RequestMethod.POST)
	public JSONObject selectProjectInfo(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return null;
		}

		String projectId = ObjectUtils.toString(params.get("projectId")).trim();

		Map<String, Object> dbObjParams = new HashMap<>();
		dbObjParams.put("PROJECT_ID", projectId);

		Map<String, Object> projectInfo = projectManagementsService.selectProjectInfo(dbObjParams);

		JSONObject jObj = new JSONObject();

		jObj.put("result", projectInfo);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/infoLeader", method = RequestMethod.POST)
	public JSONObject selectProjectLeader(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return null;
		}

		JSONObject jObj = new JSONObject();


		try
		{
			logger.info("selectProjectLeader");

			String projectId = ObjectUtils.toString(params.get("projectId")).trim();

			Map<String, Object> dbObjParams = new HashMap<>();
			dbObjParams.put("PROJECT_ID", projectId);
			dbObjParams.put("PROJECT_ROLE", "leader");

			List<Map<String, Object>> projectInfo = projectManagementsService.selectProjectMemberListBS(dbObjParams);


			String result = JSONArray.toJSONString(projectInfo);
			jObj.put("result", result);

		}catch (Exception ex)
		{
			logger.error(ex.toString());
		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/ProjectManagements/selectProject", method=RequestMethod.POST)
	public JSONObject selectProject(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		//	U_ID
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		List<Map<String, Object>> projectList = null;

		try
		{

			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

			dbObjParams.put("NOT_U_ID", UID);
			dbObjParams.put("searchProjectStatus", "1");


			String searchProjectName = ObjectUtils.toString(params.get("searchProjectName")).trim();
			if( !StringUtils.isEmpty(searchProjectName)){
				dbObjParams.put("searchProjectName", searchProjectName);
			}

			String searchLeader = ObjectUtils.toString(params.get("searchLeader")).trim();
			if( !StringUtils.isEmpty(searchLeader)){
				dbObjParams.put("searchLeader", searchLeader);
			}

			String orderStr = ObjectUtils.toString(params.get("orderStr")).trim();
			String orderType = ObjectUtils.toString(params.get("orderType")).trim();

			if( orderStr.length() == 0){
				orderStr = "NAME";
			}

			dbObjParams.put("orderStr", orderStr);

			if( orderType.length() == 0){
				orderType = "ASC";
			}

			dbObjParams.put("orderType", orderType);

			projectList = projectManagementsService.selectProjectListBySort2(dbObjParams);

		}
		catch (Exception ex)
		{
			logger.error((ex.toString()));

			return null;
		}


		String jArr = JSONArray.toJSONString(projectList) ;

		JSONObject jObj = new JSONObject();
		jObj.put("result", jArr);
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/ProjectManagements/addProjectMember", method = RequestMethod.POST)
	public JSONObject userSelfAddProjectMember(HttpServletRequest req, @RequestParam HashMap<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		String rValue = "success";


		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		param.put("uId",UID);
		param.put("role", "user");

		try {
			projectManagementsService.insertProjectMember(param);

		} catch (Exception ex) {

			rValue = "fail";

			logger.error(ex.getMessage());
		}


		JSONObject jObj = new JSONObject();
		jObj.put("result", rValue);
		return jObj;
	}

	public int getRestWeaknessCNT(Map<String,Object> project){
		String PROJECT_ID = ObjectUtils.toString(project.get("PROJECT_ID")).trim();

		int weaknessCnt = 0;

		try
		{
			weaknessCnt = projectManagementsService.selectWeaknessCNT(PROJECT_ID);
		}
		catch (Exception ex)
		{

		}

		return weaknessCnt;
	}


	@ResponseBody
	@RequestMapping(value="/ProjectManagements/selectLeaderByProjectId",method=RequestMethod.POST)
	public JSONObject selectLeaderByProjectId(HttpServletRequest req,@RequestParam HashMap<String, Object> param){

		// 리턴객체생성
		JSONObject jObj = new JSONObject();

		// 정합성검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return jObj;
		}

		// param 검증( param 내용 = PROJECT_ID )
		String PROJECT_ID = ObjectUtils.toString(param.get("PROJECT_ID")).trim();

		// 리더리스트 가져오기 ( 리턴내용 = ID,이름,팀 )
		List<HashMap<String,Object>> leaderList = projectManagementsService.selectLeaderByProjectId(PROJECT_ID);

		// 리턴
		jObj.put("result",leaderList);

		return jObj;

	}

	@RequestMapping(value="/ProjectManagements/XlsxDownload")
	public void ProjectManagementsXlsxDownload(HttpServletRequest req, HttpServletResponse res, @RequestParam HashMap<String,Object> params) throws IOException {

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return ;
		}

		// DB접근 객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<>();

		// 프로젝트 검색 필터
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

		String searchProjectName = ObjectUtils.toString(params.get("searchProjectName")).trim();
		if( !StringUtils.isEmpty(searchProjectName)){
			dbObjParams.put("searchProjectName", searchProjectName);
		}

		String searchLeaderName = ObjectUtils.toString(params.get("searchLeaderName")).trim();
		if( !StringUtils.isEmpty(searchLeaderName)){
			dbObjParams.put("searchLeaderName", searchLeaderName);
		}

		String searchUserName = ObjectUtils.toString(params.get("searchUserName")).trim();
		if( !StringUtils.isEmpty(searchUserName)){
			dbObjParams.put("searchUserName", searchUserName);
		}

		String searchStartDate = ObjectUtils.toString(params.get("searchStartDate")).trim();
		if( !StringUtils.isEmpty(searchStartDate)){
			dbObjParams.put("searchStartDate", searchStartDate);
		}

		String searchEndDate = ObjectUtils.toString(params.get("searchEndDate")).trim();
		if( !StringUtils.isEmpty(searchEndDate)){
			dbObjParams.put("searchEndDate", searchEndDate);
		}

		String endProject = ObjectUtils.toString(params.get("endProject")).trim();
		if(!Boolean.valueOf(endProject)) {
			dbObjParams.put("endProject", endProject);
		}

		switch (userLevel) {
			case "2":
				dbObjParams.put("U_ID", UID);
				break;
		}

		//정보조회
		List<HashMap<String,Object>> projectListForExcel = projectManagementsService.selectProjectListForExcel(dbObjParams);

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
		row.createCell(0).setCellValue("프로젝트명");
		row.createCell(1).setCellValue("C업무");
		row.createCell(2).setCellValue("프로젝트 담당자");
		row.createCell(3).setCellValue("프로젝트 개발자");
		row.createCell(4).setCellValue("시작일자");
		row.createCell(5).setCellValue("종료일자");
		row.createCell(6).setCellValue("Critical");
		row.createCell(7).setCellValue("High");
		row.createCell(8).setCellValue("분석개수");
		row.createCell(9).setCellValue("파일개수");
		row.createCell(10).setCellValue("예외처리");

		for(int i=0; i<projectListForExcel.size(); i++){

			String PROJECT_NAME = ObjectUtils.toString(projectListForExcel.get(i).get("PROJECT_NAME")).trim();
			String C_YN = ObjectUtils.toString(projectListForExcel.get(i).get("C_YN")).trim();
			String LEADER = ObjectUtils.toString(projectListForExcel.get(i).get("LEADER")).trim();
			String USER = ObjectUtils.toString(projectListForExcel.get(i).get("USER")).trim();
			String PROJECT_BEGIN_DATE = ObjectUtils.toString(projectListForExcel.get(i).get("PROJECT_BEGIN_DATE")).trim();
			String PROJECT_END_DATE = ObjectUtils.toString(projectListForExcel.get(i).get("PROJECT_END_DATE")).trim();
			String FL_CRITICALCNT = ObjectUtils.toString(projectListForExcel.get(i).get("FL_CRITICALCNT")).trim();
			String FL_HIGHCNT = ObjectUtils.toString(projectListForExcel.get(i).get("FL_HIGHCNT")).trim();
			String REQUESTCNT = ObjectUtils.toString(projectListForExcel.get(i).get("REQUESTCNT")).trim();
			String FILECNT = ObjectUtils.toString(projectListForExcel.get(i).get("FILECNT")).trim();
			String SUPRESSCNT = ObjectUtils.toString(projectListForExcel.get(i).get("SUPRESSCNT")).trim();
			String J_SUPRESSCNT = ObjectUtils.toString(projectListForExcel.get(i).get("J_SUPRESSCNT")).trim();

			row = sheet.createRow(rowNum++);

			row.createCell(0).setCellValue(PROJECT_NAME);
			row.createCell(1).setCellValue(C_YN);
			row.createCell(2).setCellValue(LEADER);
			row.createCell(3).setCellValue(USER);
			row.createCell(4).setCellValue(PROJECT_BEGIN_DATE);
			row.createCell(5).setCellValue(PROJECT_END_DATE);
			row.createCell(6).setCellValue(FL_CRITICALCNT);
			row.createCell(7).setCellValue(FL_HIGHCNT);
			row.createCell(8).setCellValue(REQUESTCNT);
			row.createCell(9).setCellValue(FILECNT);
			row.createCell(10).setCellValue( Integer.valueOf(SUPRESSCNT) + Integer.valueOf(J_SUPRESSCNT));

		}

		sheet.setColumnWidth(0,10000 );
		sheet.setColumnWidth(1,2000 );
		sheet.setColumnWidth(2,5000 );
		sheet.setColumnWidth(3,15000 );
		sheet.setColumnWidth(4,5000 );
		sheet.setColumnWidth(5,5000 );
		sheet.setColumnWidth(6,3000 );
		sheet.setColumnWidth(7,3000 );
		sheet.setColumnWidth(8,5000 );
		sheet.setColumnWidth(9,5000 );
		sheet.setColumnWidth(10,3000 );

		// 파일생성 (컨텐츠 타입과 파일명 지정)
		res.setContentType("ms-vnd/excel");
		res.setHeader("Content-Disposition","attachment;filename=ProjectList.xlsx");

		// 파일생성 (엑셀 파일 생성)
		workbook.write(res.getOutputStream());
		workbook.close();
	}


	@ResponseBody
	@RequestMapping(value="/ProjectManagements/showRequestListByProject",method = RequestMethod.POST)
	public JSONObject showRequestListByProject(HttpServletRequest req,@RequestParam HashMap<String,Object> params){
		// 리턴객체생성
		JSONObject jObj = new JSONObject();

		// 정합성검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return jObj;
		}

		// params
		String PROJECT_ID = ObjectUtils.toString(params.get("PROJECT_ID")).trim();

		// DB접근 객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<>();
		dbObjParams.put("PROJECT_ID",PROJECT_ID);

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

		// 해당프로젝트의 모든 분석결과 조회
		int totCnt = projectManagementsService.selectRequestListByProjectCnt(dbObjParams);
		List<HashMap<String,Object>> requestListByProject = projectManagementsService.selectRequestListByProject(dbObjParams);

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",requestListByProject);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/ProjectManagements/showSuppressListByProject",method = RequestMethod.POST)
	public JSONObject showSuppressListByProject(HttpServletRequest req,@RequestParam HashMap<String,Object> params){
		// 리턴객체생성
		JSONObject jObj = new JSONObject();

		// 정합성검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return jObj;
		}

		// params
		String PROJECT_ID = ObjectUtils.toString(params.get("PROJECT_ID")).trim();

		// DB접근 객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<>();
		dbObjParams.put("PROJECT_ID",PROJECT_ID);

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

		// 해당프로젝트의 모든 예외처리 조회
		int totCnt = projectManagementsService.selectSuppressListByProjectCnt(dbObjParams);
		List<HashMap<String,Object>> SuppressListByProject = projectManagementsService.selectSuppressListByProject(dbObjParams);

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",SuppressListByProject);

		return jObj;
	}


	@ResponseBody
	@RequestMapping(value="/ProjectManagements/searchProjectList")
	public JSONObject searchProjectList(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

		// 리턴객체생성
		JSONObject jObj = new JSONObject();

		// 정합성검증
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){
			return jObj;
		}

		// DB접근객체 생성
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		// 요청 유저 정보확인
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		if( !StringUtils.isEmpty(UID) ){
			dbObjParams.put("U_ID",UID);
		}

		// 검색
		String searchProjectName = ObjectUtils.toString(params.get("searchProjectName")).trim();
		if( !StringUtils.isEmpty(searchProjectName)){
			dbObjParams.put("searchProjectName", searchProjectName);
		}

		String searchLeaderName = ObjectUtils.toString(params.get("searchLeaderName")).trim();
		if( !StringUtils.isEmpty(searchLeaderName)){
			dbObjParams.put("searchLeaderName", searchLeaderName);
		}

		String searchUserName = ObjectUtils.toString(params.get("searchUserName")).trim();
		if( !StringUtils.isEmpty(searchUserName)){
			dbObjParams.put("searchUserName", searchUserName);
		}

		String searchStartDate = ObjectUtils.toString(params.get("searchStartDate")).trim();
		if( !StringUtils.isEmpty(searchStartDate)){
			dbObjParams.put("searchStartDate", searchStartDate);
		}

		String searchEndDate = ObjectUtils.toString(params.get("searchEndDate")).trim();
		if( !StringUtils.isEmpty(searchEndDate)){
			dbObjParams.put("searchEndDate", searchEndDate);
		}

		String endProject = ObjectUtils.toString(params.get("endProject")).trim();
		if(!StringUtils.isEmpty(endProject)) {
			dbObjParams.put("endProject", endProject);
		}

		// 페이징처리 Start
		int indexStart = 0;
		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
			indexStart =  Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());
		}
		dbObjParams.put("firstIndex", indexStart);

		int indexEnd = 10;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
			indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
		}
		dbObjParams.put("limit", indexEnd);

		int draw = 1;
		if(!StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
			draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
		}

		List<Map<String,Object>> projectList = null;
		int totCnt = 0;

		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

		if("0".equals(userLevel)){
			totCnt = projectManagementsService.selectMyProjectListCnt(dbObjParams);
			projectList = projectManagementsService.selectMyProjectList(dbObjParams);
		} else if ("2".equals(userLevel)) {
			totCnt = projectManagementsService.selectLeaderProjectListCnt(dbObjParams);
			projectList = projectManagementsService.selectLeaderProjectList(dbObjParams);
		} else if ("1".equals(userLevel)) {
			totCnt = projectManagementsService.selectAllProjectListCnt(dbObjParams);
			projectList = projectManagementsService.selectAllProjectList(dbObjParams);
		}

		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",projectList);

		return jObj;

	}





}
