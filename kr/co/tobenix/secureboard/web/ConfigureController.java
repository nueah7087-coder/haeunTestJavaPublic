package kr.co.tobenix.secureboard.web;

import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Consumer;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.sun.mail.iap.Response;
import kr.co.tobenix.crypto.cipher.ARIACipher;
import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.*;
import kr.co.tobenix.secureboard.util.CommonUtils;

import kr.co.tobenix.secureboard.util.LogUtil;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;

import static java.util.stream.Collectors.toList;


/**
 * @Description	시큐어보드 > 환경설정(관리자)
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class ConfigureController {
	
	private final static Logger logger = Logger.getLogger(ConfigureController.class);
	
	@Resource(name="configureService")
	private ConfigureService configureService;
	@Resource(name="projectSettingsService")
	private ProjectSettingsService projectSettingsService;
	@Resource(name="accountService")
	private AccountService accountService;
	@Resource(name="projectManagementsService")
	private ProjectManagementsService projectManagementsService;

	@Autowired
	private AnalysisSuppressService analysisSuppressService;

	@Autowired
	SendMailService sendMailService;

	@Autowired
	private AnalysisRequestService analysisRequestService;

	@Autowired
	private LogUtil logUtil;

	@RequestMapping(value="/Configure")
	public String Configure(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return "redirect:/j_spring_security_logout";
		}

//		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
//
//		dbObjParams.clear();
//		dbObjParams.put("useYn", "Y");
//		List<Map<String, Object>> projectList = projectSettingsService.selectProjectList(dbObjParams);
//		model.addAttribute("projectList", projectList);
//
//		//	SecureBoard 설정
//		/*
//		dbObjParams.clear();
//		dbObjParams.put("CON_MANAGE_TYPE", "SB");
//		dbObjParams.put("CON_TITLE", "JAVA_VERSION");
//		String JAVA_VERSION = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();
//
//		dbObjParams.clear();
//		dbObjParams.put("CON_MANAGE_TYPE", "SB");
//		dbObjParams.put("CON_TITLE", "ENCODING");
//		String ENCODING = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();
//
//		dbObjParams.clear();
//		dbObjParams.put("CON_MANAGE_TYPE", "SB");
//		dbObjParams.put("CON_TITLE", "ANALYSIS_MEMORY");
//		String ANALYSIS_MEMORY = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();
//
//		dbObjParams.clear();
//		dbObjParams.put("CON_MANAGE_TYPE", "SB");
//		dbObjParams.put("CON_TITLE", "FILE_CAPACITY");
//		String FILE_CAPACITY = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();
//		*/
//
//		dbObjParams.clear();
//		dbObjParams.put("SCON_TYPE", "BUILD");
//		ArrayList<HashMap<String, Object>> buildServerList = configureService.selectServerConfigure(dbObjParams);
//		for(HashMap<String, Object> buildServer : buildServerList){
//			buildServer.put("SCON_IP", CommonUtils.getDecodeBase64(ObjectUtils.toString(buildServer.get("SCON_IP")).trim()));
//			buildServer.put("SCON_PORT", CommonUtils.getDecodeBase64(ObjectUtils.toString(buildServer.get("SCON_PORT")).trim()));
//		}
//
//		dbObjParams.clear();
//		dbObjParams.put("SCON_TYPE", "ANALYSIS");
//		ArrayList<HashMap<String, Object>> analysisServerList = configureService.selectServerConfigure(dbObjParams);
//		for(HashMap<String, Object> analysisServer : analysisServerList){
//			analysisServer.put("SCON_IP", CommonUtils.getDecodeBase64(ObjectUtils.toString(analysisServer.get("SCON_IP")).trim()));
//			analysisServer.put("SCON_PORT", CommonUtils.getDecodeBase64(ObjectUtils.toString(analysisServer.get("SCON_PORT")).trim()));
//		}
//
//		/*model.addAttribute("JAVA_VERSION", JAVA_VERSION);
//		model.addAttribute("ENCODING", ENCODING);
//		model.addAttribute("ANALYSIS_MEMORY", ANALYSIS_MEMORY);
//		model.addAttribute("FILE_CAPACITY", FILE_CAPACITY);*/
//
//		model.addAttribute("buildServerList", buildServerList);
//		model.addAttribute("analysisServerList", analysisServerList);
//
//		//	형상연동 취약점 난이도 필터 설정
//		dbObjParams.clear();
//		dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
//		dbObjParams.put("CON_TITLE", "CRITICAL");
//		String CriticalValue = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();
//
//		dbObjParams.clear();
//		dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
//		dbObjParams.put("CON_TITLE", "HIGH");
//		String HighValue = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();
//
//		dbObjParams.clear();
//		dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
//		dbObjParams.put("CON_TITLE", "MEDIUM");
//		String MediumValue = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();
//
//		dbObjParams.clear();
//		dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
//		dbObjParams.put("CON_TITLE", "LOW");
//		String LowValue = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();
//
//		model.addAttribute("Critical", CriticalValue);
//		model.addAttribute("High", HighValue);
//		model.addAttribute("Medium", MediumValue);
//		model.addAttribute("Low", LowValue);
//
//
//		ArrayList<HashMap<String, Object>> analysisConfigure = configureService.selectAnalysisConfigure();
//		model.addAttribute("analysisConfigure", analysisConfigure);
//		ObjectMapper mapper = new ObjectMapper();
//		try {
//			model.addAttribute("jsonAnalysisConfigure", mapper.writeValueAsString(analysisConfigure));
//		} catch (JsonProcessingException e) {
//			e.printStackTrace();
//		}
//
//
//
//		// MSG Send config
//		HashMap<String, Object> MSGConf = analysisSuppressService.selectMSGConf();
//
//		model.addAttribute("MSGConf", MSGConf);


		
		String page = CommonUtils.getPage(req, "Configure");
		return page;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/searchUser")
	public JSONObject searchUser( HttpServletRequest req, @RequestParam HashMap<String, Object> params) {

		JSONObject jObj = new JSONObject();


		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		int indexStart = 1;
		int indexEnd = 10;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("start")).trim())){
			indexStart = Integer.parseInt(ObjectUtils.toString(params.get("start")).trim());

			indexStart++;
		}

		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("length")).trim())){
			indexEnd = Integer.parseInt(ObjectUtils.toString(params.get("length")).trim());
			indexEnd = indexStart + ( indexEnd - 1 );
		}

		int draw = 1;

		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("draw")).trim())){
			draw = Integer.parseInt(ObjectUtils.toString(params.get("draw")).trim());
		}

		//	사용자 검색
		dbObjParams.clear();
		String searchUserID = ObjectUtils.toString(params.get("searchUserID")).trim();
		if( !StringUtils.isEmpty(searchUserID)){
			dbObjParams.put("searchUserID", searchUserID);
		}

		String searchUserName = ObjectUtils.toString(params.get("searchUserName")).trim();
		if( !StringUtils.isEmpty(searchUserName)){
			dbObjParams.put("searchUserName", searchUserName);
		}

		String searchTeamName = ObjectUtils.toString(params.get("searchTeamName")).trim();
		if( !StringUtils.isEmpty(searchTeamName)){
			dbObjParams.put("searchTeamName", searchTeamName);
		}

		String searchUserAuth = ObjectUtils.toString(params.get("searchUserAuth")).trim();
		if( !StringUtils.isEmpty(searchUserAuth)){

			if( "-".equals(searchUserAuth))
			{
				searchUserAuth = "";

			}
			else
			{
				if( "S".equals(searchUserAuth))
				{
					dbObjParams.put("searchUserSpecial", "Y");
				}
				else if( "D".equals(searchUserAuth))
				{
					dbObjParams.put("searchUserDelete", "N");
				}
				else
				{
					dbObjParams.put("searchUserAuth", searchUserAuth);
				}
			}


		}
		//	\\사용자 검색

		/*
		 *환경설정 사용자 페이징 및 DefaultPageRows 처리 END
		 */

		int totCnt = configureService.selectUserListCnt(dbObjParams);


		dbObjParams.put("firstIndex", indexStart);
		dbObjParams.put("lastIndex", indexEnd);
		ArrayList<HashMap<String, Object>> userList = configureService.selectUserList(dbObjParams);

		jObj.put("draw", draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data", userList);

		return jObj;
	}

	@RequestMapping(value="/UserCreate")
	public String userCreate(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return "redirect:/j_spring_security_logout";
		}

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		dbObjParams.clear();
		dbObjParams.put("useYn", "Y");
		List<Map<String, Object>> projectList = projectSettingsService.selectProjectList(dbObjParams);
		model.addAttribute("projectList", projectList);


		String page = CommonUtils.getPage(req, "UserCreate");
		return page;
	}

	@RequestMapping(value="/SbManage")
	public String SbManage(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return "redirect:/j_spring_security_logout";
		}

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();


		ArrayList<HashMap<String, Object>> analysisConfigure = configureService.selectAnalysisConfigure();
		model.addAttribute("analysisConfigure", analysisConfigure);
		ObjectMapper mapper = new ObjectMapper();
		try {
			model.addAttribute("jsonAnalysisConfigure", mapper.writeValueAsString(analysisConfigure));
		} catch (JsonProcessingException e) {
			e.printStackTrace();
		}


		dbObjParams.clear();
		dbObjParams.put("useYn", "Y");
		List<Map<String, Object>> projectList = projectSettingsService.selectProjectList(dbObjParams);
		model.addAttribute("projectList", projectList);

		dbObjParams.clear();
		dbObjParams.put("SCON_TYPE", "BUILD");
		ArrayList<HashMap<String, Object>> buildServerList = configureService.selectServerConfigure(dbObjParams);
		for(HashMap<String, Object> buildServer : buildServerList){
			buildServer.put("SCON_IP", CommonUtils.getDecodeBase64(ObjectUtils.toString(buildServer.get("SCON_IP")).trim()));
			buildServer.put("SCON_PORT", CommonUtils.getDecodeBase64(ObjectUtils.toString(buildServer.get("SCON_PORT")).trim()));
		}

		dbObjParams.clear();
		dbObjParams.put("SCON_TYPE", "ANALYSIS");
		ArrayList<HashMap<String, Object>> analysisServerList = configureService.selectServerConfigure(dbObjParams);
		for(HashMap<String, Object> analysisServer : analysisServerList){
			analysisServer.put("SCON_IP", CommonUtils.getDecodeBase64(ObjectUtils.toString(analysisServer.get("SCON_IP")).trim()));
			analysisServer.put("SCON_PORT", CommonUtils.getDecodeBase64(ObjectUtils.toString(analysisServer.get("SCON_PORT")).trim()));
		}

		// 전수분석서버
		dbObjParams.clear();
		dbObjParams.put("SCON_TYPE","JUNSUANALYSIS");
		ArrayList<HashMap<String, Object>> junsuAnalysisServerList = configureService.selectServerConfigure(dbObjParams);
		for(HashMap<String, Object> junsuAnalysisServer : junsuAnalysisServerList){
			junsuAnalysisServer.put("SCON_IP", CommonUtils.getDecodeBase64(ObjectUtils.toString(junsuAnalysisServer.get("SCON_IP")).trim()));
			junsuAnalysisServer.put("SCON_PORT", CommonUtils.getDecodeBase64(ObjectUtils.toString(junsuAnalysisServer.get("SCON_PORT")).trim()));
		}

		model.addAttribute("buildServerList", buildServerList);
		model.addAttribute("analysisServerList", analysisServerList);
		model.addAttribute("junsuAnalysisServerList",junsuAnalysisServerList);


		String page = CommonUtils.getPage(req, "SbManage");
		return page;
	}

	@RequestMapping(value="/IlManage")
	public String IlManage(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return "redirect:/j_spring_security_logout";
		}

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

		//	형상연동 취약점 난이도 필터 설정
		dbObjParams.clear();
		dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
		dbObjParams.put("CON_TITLE", "CRITICAL");
		String CriticalValue = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();

		dbObjParams.clear();
		dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
		dbObjParams.put("CON_TITLE", "HIGH");
		String HighValue = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();

		dbObjParams.clear();
		dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
		dbObjParams.put("CON_TITLE", "MEDIUM");
		String MediumValue = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();

		dbObjParams.clear();
		dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
		dbObjParams.put("CON_TITLE", "LOW");
		String LowValue = ObjectUtils.toString(configureService.selectConfigure(dbObjParams).get("VALUE")).trim();

		model.addAttribute("Critical", CriticalValue);
		model.addAttribute("High", HighValue);
		model.addAttribute("Medium", MediumValue);
		model.addAttribute("Low", LowValue);


		String page = CommonUtils.getPage(req, "IlManage");
		return page;
	}

	@RequestMapping(value="/MsgManage")
	public String MsgManage(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return "redirect:/j_spring_security_logout";
		}

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();



		String page = CommonUtils.getPage(req, "MsgManage");
		return page;
	}
	
	//	[ 사용자 권한 설정 ]
	//	사용자 권한 설정 > 사용자 권한변경
	@ResponseBody
	@RequestMapping(value="/Configure/userManage/setUser")
	public JSONObject UserManageSetUser( HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		JSONObject jObj = new JSONObject();
		jObj.put("STATUS", "FAIL");
		
		String dataType = ObjectUtils.toString(params.get("dataType")).trim();
		if(StringUtils.isEmpty(dataType)){ return null; }
		
		String U_ID = null;
		String AUTH = null;
		String TEAM = null;
		String NAME = null;
		String EMAIL = null;
		String SPECIAL = "N";
		// String PROJECT = null;
		String date = CommonUtils.getNowTimeStamp();
		
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		if(dataType.equals("ALL")) {
			String dataStr = ObjectUtils.toString(params.get("data")).trim();
			if(StringUtils.isEmpty(dataStr)){ return null; }
			
			ArrayList<HashMap<String, Object>> dataList = null;
			try {
				dataList = new ObjectMapper().readValue(dataStr, ArrayList.class);
				for(HashMap<String, Object> hashMap : dataList){
					U_ID = ObjectUtils.toString(hashMap.get("U_ID")).trim();
					AUTH = ObjectUtils.toString(hashMap.get("AUTH")).trim();
					NAME = ObjectUtils.toString(hashMap.get("NAME")).trim();
					TEAM = ObjectUtils.toString(hashMap.get("TEAM")).trim();
					EMAIL = ObjectUtils.toString(hashMap.get("EMAIL")).trim();
					// PROJECT = ObjectUtils.toString(hashMap.get("PROJECT")).trim();
					SPECIAL = ObjectUtils.toString(hashMap.get("SPECIAL")).trim();


					// 2020-06-04
					// 권한 변경시 프로젝트 맴버를 삭제 하는 로직 제거
//					dbObjParams.clear();
//					dbObjParams.put("U_ID", U_ID);
//					HashMap<String, Object> user = configureService.selectUserAuth(dbObjParams);
//
//					if(!ObjectUtils.toString(user.get("U_AUTH")).trim().equals(AUTH)) {
//						configureService.deleteProjectMember(dbObjParams);
//					}

					dbObjParams.clear();
					dbObjParams.put("U_AUTH", AUTH);
					dbObjParams.put("U_REGDATE", date);
					dbObjParams.put("U_ID", U_ID);
					dbObjParams.put("NAME", NAME);
					dbObjParams.put("TEAM", TEAM);
					dbObjParams.put("EMAIL", EMAIL);
					dbObjParams.put("SPECIAL", SPECIAL);
					// dbObjParams.put("PROJECT", PROJECT);
					//configureService.updateUser(dbObjParams);

					configureService.updateTBUser(dbObjParams);
					configureService.updateTBAuth(dbObjParams);

					/*configureService.updateUserName(dbObjParams);*/

					// 사용자 정보 변경시, 로그 기록
					HttpSession session = req.getSession();
					String TYPE = "USER";
					String UID = ObjectUtils.toString(session.getAttribute("UID"));
					String TARGETUID = U_ID;
					String CONTENT = "사용자 정보 변경 : "+dbObjParams.toString();
					String IP = req.getRemoteAddr();
					logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);
				}
			} catch (JsonParseException e) {
				logger.error(e.getMessage());
				return null;
			} catch (JsonMappingException e) {
				logger.error(e.getMessage());
				return null;
			} catch (IOException e) {
				logger.error(e.getMessage());
				return null;
			}
		} else if(dataType.equals("ONE")) {			
			U_ID = ObjectUtils.toString(params.get("U_ID")).trim();
			AUTH = ObjectUtils.toString(params.get("AUTH")).trim();
			NAME = ObjectUtils.toString(params.get("NAME")).trim();
			TEAM = ObjectUtils.toString(params.get("TEAM")).trim();
			EMAIL = ObjectUtils.toString(params.get("EMAIL")).trim();
			SPECIAL = ObjectUtils.toString(params.get("SPECIAL")).trim();
			// PROJECT = ObjectUtils.toString(params.get("PROJECT")).trim();


			// 2020-06-04
			// 권한 변경시 프로젝트 맴버를 삭제 하는 로직 제거
//			dbObjParams.clear();
//			dbObjParams.put("U_ID", U_ID);
//			HashMap<String, Object> user = configureService.selectUserAuth(dbObjParams);


//			if(!ObjectUtils.toString(user.get("U_AUTH")).trim().equals(AUTH)) {
//				configureService.deleteProjectMember(dbObjParams);
//			}
			
			dbObjParams.clear();
			dbObjParams.put("U_AUTH", AUTH);
			dbObjParams.put("U_REGDATE", date);
			dbObjParams.put("U_ID", U_ID);
			dbObjParams.put("NAME", NAME);
			dbObjParams.put("TEAM", TEAM);
			dbObjParams.put("EMAIL", EMAIL);
			dbObjParams.put("SPECIAL", SPECIAL);
			// dbObjParams.put("PROJECT", PROJECT);
			//configureService.updateUser(dbObjParams);

			configureService.updateTBUser(dbObjParams);
			configureService.updateTBAuth(dbObjParams);

			// 사용자 정보 변경시, 로그 기록
			HttpSession session = req.getSession();
			String TYPE = "USER";
			String UID = ObjectUtils.toString(session.getAttribute("UID"));
			String TARGETUID = U_ID;
			String CONTENT = "사용자 정보 변경 : "+dbObjParams.toString();
			String IP = req.getRemoteAddr();
			logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);

		} else {
			return null;
		}
		
		jObj.put("U_REGDATE", date);
		jObj.put("dataType", dataType);
		jObj.put("STATUS", "OK");
		return jObj;
	}
	//	\\[ 사용자 권한 설정 ]
	
	//	[ 사용자 생성 ]
	@ResponseBody
	@RequestMapping(value="/Configure/userManage/createUser")
	public JSONObject CreateUser(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		JSONObject jObj = new JSONObject();

//		if( !configureService.checkUserLimit() )
//		{
//			jObj.put("msg", "사용자 라이센스 초과.");
//			jObj.put("status", "fail");
//
//			return jObj;
//		}


		String userID = ObjectUtils.toString(params.get("userID")).trim();
		if(StringUtils.isEmpty(userID)){ return null; }
		String userPW = ObjectUtils.toString(params.get("userPW")).trim();
		if(StringUtils.isEmpty(userPW)){ return null; }
		String userTeam = ObjectUtils.toString(params.get("userTeam")).trim();
		String userName = ObjectUtils.toString(params.get("userName")).trim();
		if(StringUtils.isEmpty(userName)){ return null; }
		String userAuth = ObjectUtils.toString(params.get("userAuth")).trim();
		if(StringUtils.isEmpty(userAuth)){ return null; }
		// String projectId = ObjectUtils.toString(params.get("projectId")).trim();
		String userEmail = ObjectUtils.toString(params.get("userEmail")).trim();
		//if(StringUtils.isEmpty(userEmail)){ return null; }


		//	사용자 ID 중복 검사
		int countUser = Integer.parseInt(ObjectUtils.toString(configureService.selectUser(userID)).trim());
		if(countUser != 0){
			jObj.put("msg", "사용중인 ID가 있습니다.");
			jObj.put("status", "fail");
		} else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.put("ID", userID);
			dbObjParams.put("PWD", CommonUtils.getHashSHA256(userPW));
			dbObjParams.put("TEAM", userTeam);
			dbObjParams.put("NAME", userName);
			dbObjParams.put("U_AUTH", userAuth);
			dbObjParams.put("U_SSO", "N");
			dbObjParams.put("EMAIL", userEmail);
			// dbObjParams.put("PROJECT_ID", projectId);
			//configureService.insertUser(dbObjParams);

			// 사용자 Insert
			configureService.insertTBUser(dbObjParams);

			// U_ID 구하기
			HashMap<String, Object> maxInfo = configureService.selectMaxID();

			String U_ID = ObjectUtils.toString(maxInfo.get("U_ID")).trim();

			dbObjParams.put("U_ID", U_ID);

			// 권한 등록
			configureService.insertTBAuth(dbObjParams);



			// 공통 프로젝트 등록
			try
			{
				// 공통 프로젝트 검색 후 등록
				HashMap<String, Object> projectInfo = configureService.selectCommonProject();

				if( projectInfo != null)
				{
					String PROJECT_ID = ObjectUtils.toString(projectInfo.get("PROJECT_ID")).trim();

					// 기본 프로젝트 등록
					HashMap<String, Object> dbObjParams2 = new HashMap<String, Object>();
					dbObjParams2.put("projectId", PROJECT_ID);
					dbObjParams2.put("role", "user");
					dbObjParams2.put("uId", U_ID);

					projectManagementsService.insertProjectMember(dbObjParams2);
				}
			}
			catch (Exception ex)
			{
				logger.error(ex.toString());
			}

			// 사용자 등록 시, 로그 기록
			HttpSession session = req.getSession();
			String TYPE = "USER";
			String UID = ObjectUtils.toString(session.getAttribute("UID"));
			String TARGETUID = U_ID;
			String CONTENT = "사용자 등록 : "+"ID : "+userID + " TEAM : "+userTeam + " NAME " + userName;
			String IP = req.getRemoteAddr();
			logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);


			jObj.put("msg", "등록 완료되었습니다.");
			jObj.put("status", "ok");
		}

		return jObj;
	}
	//	\\[ 사용자 생성 ]

	@ResponseBody
	@RequestMapping(value="/Configure/userManage/resetPassword", method=RequestMethod.POST)
	public JSONObject ResetPassword(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String uid = ObjectUtils.toString(params.get("uid")).trim();
		String id = ObjectUtils.toString(params.get("id")).trim();

		// 랜덤 비밀번호 생성
		//String userPW = CommonUtils.getRamdomPassword(10);  // 메일전송시 쓸 랜덤 비밀번호
		String userPW = "94D2E0546479D86EB6D20513741BA22AC90C7154FF6598B420BB024253AABF7C";

		JSONObject jObj = new JSONObject();

		try {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.put("PWD", userPW);
			dbObjParams.put("U_ID", uid);
			accountService.updateUserPW(dbObjParams);

			jObj.put("msg", "비밀번호가 초기화 되었습니다.");
			jObj.put("status", "ok");
		} catch (Exception ex) {
			logger.error(ex.toString());

			jObj.put("msg", "비밀번호 초기화 실패. 잠시후 다시 시도해 주십시요.");
			jObj.put("status", "fail");
		}

		// 사용자 비밀번호 초기화 시, 로그 기록
		HttpSession session = req.getSession();
		String TYPE = "USER";
		String UID = ObjectUtils.toString(session.getAttribute("UID"));
		String TARGETUID = uid;
		String CONTENT = "사용자 비밀번호 초기화";
		String IP = req.getRemoteAddr();
		logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);

		/* 비밀번호 EMAIL 전송이 아닌 일반 비밀번호 업데이트로 수정
		try {
			String MANAGER_EMAIL = CommonUtils.filterFilePath(PropVO.MANAGER_EMAIL);

			// Email select
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.put("ID", id);

			String userEMail = accountService.selectUserEmail(dbObjParams);

			// Email 정보가 있으면 발송
			if( userEMail.trim().length() > 0 )
			{
				HashMap<String, Object> mailParams = new HashMap<String, Object>();
				mailParams.put("from", MANAGER_EMAIL);
				mailParams.put("to", userEMail);
				mailParams.put("pw", userPW);


				if( sendMailService.sendMail(mailParams) )
				{

					dbObjParams.put("PWD", CommonUtils.getHashSHA256(userPW));
					accountService.updateUserPWID(dbObjParams);


					jObj.put("msg", "초기화된 비밀번호가 메일로 발송 되었습니다.");
					jObj.put("status", "ok");

				}
				else
				{
					jObj.put("msg", "비밀번호 초기화 실패. 잠시후 다시 시도해 주십시요.");
					jObj.put("status", "fail");
				}

			}
			else
			{
				jObj.put("msg", "등록된 EMail 정보가 없어 비밀번호 초기화를 진행 할 수 없습니다.");
				jObj.put("status", "fail");
			}



		}
		catch (Exception ex)
		{
			logger.error(ex.toString());

			jObj.put("msg", "비밀번호 초기화 실패. 잠시후 다시 시도해 주십시요.");
			jObj.put("status", "fail");
		}
		*/


		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/userManage/deleteUser")
	public JSONObject DeleteUser(HttpServletRequest req, @RequestParam HashMap<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		JSONObject jObj = new JSONObject();

		try {
			ArrayList<HashMap<String, Object>> projectMember = configureService.selectProjectMember(param);

			if(projectMember.size() > 0) {
				configureService.deleteProjectMember(param);
			}

			configureService.deleteUser(param);

			jObj.put("msg", "success");

			// 사용자 비활성화 시, 로그 기록
			HttpSession session = req.getSession();
			String TYPE = "USER";
			String UID = ObjectUtils.toString(session.getAttribute("UID"));
			String TARGETUID = ObjectUtils.toString(param.get("U_ID"));
			String CONTENT = "사용자 비활성화";
			String IP = req.getRemoteAddr();
			logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);

			return jObj;
		} catch (Exception ex) {
			logger.error(ex.getMessage());
		}



		jObj.put("msg", "fail");
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/userManage/deleteUserCancel")
	public JSONObject DeleteUserCancel(HttpServletRequest req, @RequestParam HashMap<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		JSONObject jObj = new JSONObject();

		try {

//			if( !configureService.checkUserLimit() )
//			{
//				jObj.put("msg", "사용자 라이센스 초과.");
//				jObj.put("status", "fail");
//
//				return jObj;
//			}

			configureService.deleteUserCancel(param);

			
			
			// 공통 프로젝트 등록
			try
			{
				String U_ID = param.get("U_ID").toString();
				
				
				// 공통 프로젝트 검색 후 등록
				HashMap<String, Object> projectInfo = configureService.selectCommonProject();

				if( projectInfo != null)
				{
					String PROJECT_ID = ObjectUtils.toString(projectInfo.get("PROJECT_ID")).trim();

					// 기본 프로젝트 등록
					HashMap<String, Object> dbObjParams2 = new HashMap<String, Object>();
					dbObjParams2.put("projectId", PROJECT_ID);
					dbObjParams2.put("role", "user");
					dbObjParams2.put("uId", U_ID);

					projectManagementsService.insertProjectMember(dbObjParams2);
				}
			}
			catch (Exception ex)
			{
				logger.error(ex.toString());
			}



			// 사용자 활성화 시, 로그 기록
			HttpSession session = req.getSession();
			String TYPE = "USER";
			String UID = ObjectUtils.toString(session.getAttribute("UID"));
			String TARGETUID = ObjectUtils.toString(param.get("U_ID"));
			String CONTENT = "사용자 활성화";
			String IP = req.getRemoteAddr();
			logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);
			
			
			
			
			
			
			jObj.put("msg", "success");
			return jObj;
		} catch (Exception ex) {
			logger.error(ex.getMessage());
		}

		jObj.put("msg", "fail");
		return jObj;
	}

	//	[ SecureBoard 설정 ]

	/*
	//	SecureBoard 설정 > 분석 자바 버전설정
	@ResponseBody
	@RequestMapping(value="/Configure/sbManage/setJavaVersion", method=RequestMethod.POST)
	public JSONObject SetJavaVersion(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String val = ObjectUtils.toString(params.get("Val")).trim();
		if(StringUtils.isEmpty(val)){ return null; }
		else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("CON_MANAGE_TYPE", "SB");
			dbObjParams.put("CON_TITLE", "JAVA_VERSION");
			dbObjParams.put("CON_VALUE", CommonUtils.filterXSS(val));
			configureService.updateConfigure(dbObjParams);

			JSONObject jObj = new JSONObject();
			return jObj;
		}
	}
	*/

	/*
	//	SecureBoard 설정 > 분석 인코딩 설정
	@ResponseBody
	@RequestMapping(value="/Configure/sbManage/setEncoding", method=RequestMethod.POST)
	public JSONObject setEncoding(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String val = ObjectUtils.toString(params.get("Val")).trim();
		if(StringUtils.isEmpty(val)){ return null; }
		else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("CON_MANAGE_TYPE", "SB");
			dbObjParams.put("CON_TITLE", "ENCODING");
			dbObjParams.put("CON_VALUE", CommonUtils.filterXSS(val));
			configureService.updateConfigure(dbObjParams);

			JSONObject jObj = new JSONObject();
			return jObj;
		}
	}
	*/

	/*
	//	SecureBoard 설정 > 분석 메모리 설정
	@ResponseBody
	@RequestMapping(value="/Configure/sbManage/setMemory", method=RequestMethod.POST)
	public JSONObject SetMemory(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String val = ObjectUtils.toString(params.get("Val")).trim();
		if(StringUtils.isEmpty(val)){ return null; }
		else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("CON_MANAGE_TYPE", "SB");
			dbObjParams.put("CON_TITLE", "ANALYSIS_MEMORY");
			dbObjParams.put("CON_VALUE", CommonUtils.filterXSS(val));
			configureService.updateConfigure(dbObjParams);

			JSONObject jObj = new JSONObject();
			return jObj;
		}
	}
	*/

	/*
	//	SecureBoard 설정 > 분석 소스파일 용량 설정
	@ResponseBody
	@RequestMapping(value="/Configure/sbManage/setFileCapacity", method=RequestMethod.POST)
	public JSONObject SetFileCapacity(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String val = ObjectUtils.toString(params.get("Val")).trim();
		if(StringUtils.isEmpty(val)){ return null; }
		else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("CON_MANAGE_TYPE", "SB");
			dbObjParams.put("CON_TITLE", "FILE_CAPACITY");
			dbObjParams.put("CON_VALUE", CommonUtils.filterXSS(val));
			configureService.updateConfigure(dbObjParams);

			JSONObject jObj = new JSONObject();
			return jObj;
		}
	}
	*/

	//	SecureBoard 설정 > 빌드서버 추가삭제
	@ResponseBody
	@RequestMapping(value="/Configure/sbManage/setBuildServer", method=RequestMethod.POST)
	public JSONObject SetBuildServer(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		String dataStr = ObjectUtils.toString(params.get("data")).trim();
		if (StringUtils.isEmpty(dataStr)) {
			return null;
		}

		try {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("SCON_TYPE", "BUILD");
			configureService.deleteServerConfigure(dbObjParams);

			ArrayList<HashMap<String, Object>> dataList = new ObjectMapper().readValue(dataStr, ArrayList.class);
			for (HashMap<String, Object> dataMap : dataList) {
				dbObjParams.clear();
				dbObjParams.put("SCON_TYPE", "BUILD");
				dbObjParams.put("SCON_SERVER_NUM", CommonUtils.filterXSS(ObjectUtils.toString(dataMap.get("NUM")).trim()));
				dbObjParams.put("SCON_IP", CommonUtils.filterXSS(CommonUtils.getEncodeBase64(ObjectUtils.toString(dataMap.get("IP")).trim())));
				dbObjParams.put("SCON_PORT", CommonUtils.filterXSS(CommonUtils.getEncodeBase64(ObjectUtils.toString(dataMap.get("PORT")).trim())));
				dbObjParams.put("BUILD_TYPE", CommonUtils.filterXSS(ObjectUtils.toString(dataMap.get("TYPE")).trim()));
				configureService.insertServerConfigure(dbObjParams);
			}

			JSONObject jObj = new JSONObject();
			return jObj;

		} catch (JsonParseException e) {
			logger.error(e.getMessage());
			return null;

		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
			return null;

		} catch (IOException e) {
			logger.error(e.getMessage());
			return null;
		}
	}

	//	SecureBoard 설정 > 분석서버 추가삭제
	@ResponseBody
	@RequestMapping(value="/Configure/sbManage/setAnalysisServer", method=RequestMethod.POST)
	public JSONObject SetAnalysisServer(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		String dataStr = ObjectUtils.toString(params.get("data")).trim();
		if(StringUtils.isEmpty(dataStr)){ return null; }
		else {
			try {
				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
				dbObjParams.clear();
				dbObjParams.put("SCON_TYPE", "ANALYSIS");
				configureService.deleteServerConfigure(dbObjParams);

				ArrayList<HashMap<String, Object>> dataList = new ObjectMapper().readValue(dataStr, ArrayList.class);
				for(HashMap<String, Object> dataMap : dataList){
					dbObjParams.clear();
					dbObjParams.put("SCON_TYPE", "ANALYSIS");
					dbObjParams.put("SCON_SERVER_NUM", CommonUtils.filterXSS(ObjectUtils.toString(dataMap.get("NUM")).trim()));
					dbObjParams.put("SCON_IP", CommonUtils.filterXSS(CommonUtils.getEncodeBase64(ObjectUtils.toString(dataMap.get("IP")).trim())));
					dbObjParams.put("SCON_PORT", CommonUtils.filterXSS(CommonUtils.getEncodeBase64(ObjectUtils.toString(dataMap.get("PORT")).trim())));
					configureService.insertServerConfigure(dbObjParams);
				}

				JSONObject jObj = new JSONObject();
				return jObj;
			} catch (JsonParseException e) {
				logger.error(e.getMessage());
				return null;
			} catch (JsonMappingException e) {
				logger.error(e.getMessage());
				return null;
			} catch (IOException e) {
				logger.error(e.getMessage());
				return null;
			}
		}
	}
	//	\\[ SecureBoard 설정 ]

	@ResponseBody
	@RequestMapping(value="/Configure/sbManage/setJunsuAnalysisServer", method=RequestMethod.POST)
	public JSONObject SetJunsuAnalysisServer(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

		String dataStr = ObjectUtils.toString(params.get("data")).trim();
		if(StringUtils.isEmpty(dataStr)){ return null; }
		else {
			try {
				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
				dbObjParams.clear();
				dbObjParams.put("SCON_TYPE", "JUNSUANALYSIS");
				configureService.deleteServerConfigure(dbObjParams);

				ArrayList<HashMap<String, Object>> dataList = new ObjectMapper().readValue(dataStr, ArrayList.class);
				for(HashMap<String, Object> dataMap : dataList){
					dbObjParams.clear();
					dbObjParams.put("SCON_TYPE", "JUNSUANALYSIS");
					dbObjParams.put("SCON_SERVER_NUM", CommonUtils.filterXSS(ObjectUtils.toString(dataMap.get("NUM")).trim()));
					dbObjParams.put("SCON_IP", CommonUtils.filterXSS(CommonUtils.getEncodeBase64(ObjectUtils.toString(dataMap.get("IP")).trim())));
					dbObjParams.put("SCON_PORT", CommonUtils.filterXSS(CommonUtils.getEncodeBase64(ObjectUtils.toString(dataMap.get("PORT")).trim())));
					configureService.insertServerConfigure(dbObjParams);
				}
				JSONObject jObj = new JSONObject();
				return jObj;
			} catch (JsonParseException e) {
				logger.error(e.getMessage());
				return null;
			} catch (JsonMappingException e) {
				logger.error(e.getMessage());
				return null;
			} catch (IOException e) {
				logger.error(e.getMessage());
				return null;
			}
		}
	}
	//	\\[ SecureBoard 설정 ]

	//	[ 형상연동 취약점 난이도 필터 설정 ]
	//	형상연동 취약점 난이도 필터 설정 > Critical 취약점 포함여부
	@ResponseBody
	@RequestMapping(value="/Configure/interlockManage/setCritical", method=RequestMethod.POST)
	public JSONObject InterlockManageSetCritical(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String val = ObjectUtils.toString(params.get("Val")).trim();
		if(StringUtils.isEmpty(val)){ return null; }
		else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
			dbObjParams.put("CON_TITLE", "CRITICAL");
			dbObjParams.put("CON_VALUE", CommonUtils.filterXSS(val));
			configureService.updateConfigure(dbObjParams);

			JSONObject jObj = new JSONObject();
			return jObj;
		}
	}

	//	형상연동 취약점 난이도 필터 설정 > High 취약점 포함여부
	@ResponseBody
	@RequestMapping(value="/Configure/interlockManage/setHigh", method=RequestMethod.POST)
	public JSONObject InterlockManageSetHigh(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String val = ObjectUtils.toString(params.get("Val")).trim();
		if(StringUtils.isEmpty(val)){ return null; }
		else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
			dbObjParams.put("CON_TITLE", "HIGH");
			dbObjParams.put("CON_VALUE", CommonUtils.filterXSS(val));
			configureService.updateConfigure(dbObjParams);

			JSONObject jObj = new JSONObject();
			return jObj;
		}
	}

	//	형상연동 취약점 난이도 필터 설정 > Medium 취약점 포함여부
	@ResponseBody
	@RequestMapping(value="/Configure/interlockManage/setMedium", method=RequestMethod.POST)
	public JSONObject InterlockManageSetMedium(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String val = ObjectUtils.toString(params.get("Val")).trim();
		if(StringUtils.isEmpty(val)){ return null; }
		else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
			dbObjParams.put("CON_TITLE", "MEDIUM");
			dbObjParams.put("CON_VALUE", CommonUtils.filterXSS(val));
			configureService.updateConfigure(dbObjParams);

			JSONObject jObj = new JSONObject();
			return jObj;
		}
	}

	//	형상연동 취약점 난이도 필터 설정 > Low 취약점 포함여부
	@ResponseBody
	@RequestMapping(value="/Configure/interlockManage/setLow", method=RequestMethod.POST)
	public JSONObject InterlockManageSetLow(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String val = ObjectUtils.toString(params.get("Val")).trim();
		if(StringUtils.isEmpty(val)){ return null; }
		else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.clear();
			dbObjParams.put("CON_MANAGE_TYPE", "INTERLOCK");
			dbObjParams.put("CON_TITLE", "LOW");
			dbObjParams.put("CON_VALUE", CommonUtils.filterXSS(val));
			configureService.updateConfigure(dbObjParams);

			JSONObject jObj = new JSONObject();
			return jObj;
		}
	}
	//	\\[ 형상연동 취약점 난이도 필터 설정 ]


	@ResponseBody
	@RequestMapping(value = "/Configure/updateAnalysisConfigure", method = RequestMethod.POST)
	public JSONObject UpdateAnalysisConfigure(HttpServletRequest req, @RequestParam HashMap<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (isAuthorizedUser == false) {
			return null;
		}

		configureService.updateAnalysisConfigure(param);

		ObjectMapper mapper = new ObjectMapper();
		JSONObject jObj = new JSONObject();

		ArrayList<HashMap<String, Object>> analysisConfigure = configureService.selectAnalysisConfigure();
		try {
			jObj.put("analysisConfigure", mapper.writeValueAsString(analysisConfigure));
		} catch (JsonProcessingException e) {
			e.printStackTrace();
		}
		return jObj;
	}

	@RequestMapping(value="/encrypt")
	public String enc(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {

		return "admin/encrypt";
	}

	@RequestMapping(value="/encrypt/enc", method={RequestMethod.POST})
	@ResponseBody
	public JSONObject strenc(HttpSession session, @RequestBody HashMap<String, Object> param) {


		String src = param.get("str").toString();

		String enc = "";

		JSONObject jObj = new JSONObject();

		try
		{
			ARIACipher cipher = new ARIACipher("fortify_secureboard");


			enc = cipher.encryptString(src);

			jObj.put("result",enc);
		}catch (Exception ex)
		{
			logger.error(ex.toString());
		}

		return jObj;
	}

	@RequestMapping(value="/encrypt/dec", method={RequestMethod.POST})
	@ResponseBody
	public JSONObject strdec(HttpSession session, @RequestBody HashMap<String, Object> param) {

		String src = param.get("str").toString();

		String dec = "";

		JSONObject jObj = new JSONObject();

		try
		{

			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			dec = cipher.decryptString(src);

			jObj.put("result",dec);
			
		}catch (Exception ex)
		{
			logger.error(ex.toString());
		}

		return jObj;
	}
	
	@RequestMapping(value="/createPassword",  method=RequestMethod.POST)
	@ResponseBody
	public JSONObject createPassword(HttpServletRequest req
			, @RequestParam HashMap<String, Object> params) {

		String src = params.get("csrNo").toString();
		String enc = "";
		JSONObject jObj = new JSONObject();

		try
		{
			//ARIACipher cipher = new ARIACipher("fortify_secureboard");
			//enc = cipher.encryptString(src);
			enc = CommonUtils.getHashSHA256(src);
			/*
			 * 하나은행 요청사항 : 인증번호 = 8자리 (앞8자리 subString)
			 * */
			enc = enc.substring(0, 8);
			
			jObj.put("msg",enc);
			
		}catch (Exception ex)
		{
			logger.error(ex.toString());
		}
		
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/SyncDirectory",method = RequestMethod.POST)
	public JSONObject SyncDirectory(HttpServletRequest req
			, @RequestParam HashMap<String, Object> params) throws UnsupportedEncodingException {

		// 리턴객체 생성
		JSONObject jObj = new JSONObject();

		// 싱크할 파일이 있는지 확인
		ArrayList<HashMap<String,Object>> syncTargetList = configureService.getSyncTarget();
		if(syncTargetList.isEmpty()){
			jObj.put("msg","동기화 할 내역이 존재하지않습니다.");
			return jObj;
		}
		// DirectorySync 시작

		List<String> SecureBoardServerIPList = analysisRequestService.getSecureBoardIPList();

		for(HashMap<String,Object> syncTargetMap : syncTargetList){

			String FL_ID = ObjectUtils.toString(syncTargetMap.get("FL_ID")).trim();
			String B_BUILDTYPE = ObjectUtils.toString(syncTargetMap.get("B_BUILDTYPE")).trim();
			int fileTransferErrorCnt = 0;

			// FL_ID를 사용하여 경로 가져오기
			String FL_FPRNAME = "";
			String FL_XMLNAME = "";
			String FL_PDFNAME = "";
			if(B_BUILDTYPE.equals("0")) {
				HashMap<String, Object> fileDirMap = configureService.getFileDirByFL_ID(FL_ID);
				if (fileDirMap == null) {
					configureService.updateSyncFileLogs(FL_ID);
					continue;
				}
				FL_FPRNAME = CommonUtils.getDecodeBase64(fileDirMap.get("FL_FPRNAME").toString().trim());
				FL_XMLNAME = CommonUtils.getDecodeBase64(fileDirMap.get("FL_XMLNAME").toString().trim());
				FL_PDFNAME = CommonUtils.getDecodeBase64(fileDirMap.get("FL_PDFNAME").toString().trim());
			}else if(B_BUILDTYPE.equals("1")){
				HashMap<String, Object> fileDirMap = configureService.getJunsuFileDirByFL_ID(FL_ID);
				if (fileDirMap == null) {
					configureService.updateSyncFileLogs(FL_ID);
					continue;
				}
				FL_FPRNAME = CommonUtils.getDecodeBase64(fileDirMap.get("FL_FPRNAME").toString().trim());
				FL_XMLNAME = CommonUtils.getDecodeBase64(fileDirMap.get("FL_XMLNAME").toString().trim());
				FL_PDFNAME = CommonUtils.getDecodeBase64(fileDirMap.get("FL_PDFNAME").toString().trim());
			}

			File fprFile = new File(FL_FPRNAME);
			File xmlFile = new File(FL_XMLNAME);
			File pdfFile = new File(FL_PDFNAME);

			// 필터파일 생성
			String FL_FILTERNAME = FL_FPRNAME.replace(".fpr",".txt");
			File filterFile = new File(FL_FILTERNAME);

			// 파일이 존재하지않을경우
			if(!fprFile.exists() && !xmlFile.exists() && !pdfFile.exists() && !filterFile.exists()){

				// trycnt ++ 후 종료 , try cnt > 2 일경우에는 Y로 바꾸고 진행
				configureService.incrementTryCount(FL_ID);
				int trycnt = configureService.getTryCount(FL_ID);
				if(trycnt > 2){
					configureService.updateSyncFileLogs(FL_ID);
				}
				continue;
			}

			// 파일이 존재할경우 파일 전송 시작
			File[] fileSyncArr = {fprFile, xmlFile, pdfFile,filterFile};
			String encodedFileDir = URLEncoder.encode(fprFile.getParent(), "UTF-8");

			// 두 서버에 모두 전송
			for(String SecureBoardServerIP : SecureBoardServerIPList){
				String fileSyncUrl = "http://" + SecureBoardServerIP + ":"+PropVO.SECUREBOARD_MANAGEMENT_PORT+"/SecureBoard/AnalysisRequest/SyncDirectory?saveDir=" + encodedFileDir;
				try{
					// API 엔드포인트에 HTTP 연결 생성
					URL url = new URL(fileSyncUrl);
					HttpURLConnection connection = (HttpURLConnection) url.openConnection();
					connection.setDoOutput(true);
					connection.setRequestMethod("POST");

					// 파일 전송을 위한 데이터 구성
					String boundary = "*****" + Long.toString(System.currentTimeMillis()) + "*****";
					connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

					// 파일 전송 로직
					DataOutputStream outputStream = new DataOutputStream(connection.getOutputStream());
					for (File file : fileSyncArr) {
						String fileName = file.getName();

						// 파일 데이터 작성
						outputStream.writeBytes("--" + boundary + "\r\n");
						outputStream.writeBytes("Content-Disposition: form-data; name=\"fileSyncArr\"; filename=\"" + fileName + "\"\r\n");
						outputStream.writeBytes("\r\n");

						// 파일 내용 작성
						FileInputStream fileInputStream = new FileInputStream(file);
						byte[] buffer = new byte[4096];
						int bytesRead;
						while ((bytesRead = fileInputStream.read(buffer)) != -1) {
							outputStream.write(buffer, 0, bytesRead);
						}
						outputStream.writeBytes("\r\n");
						fileInputStream.close();
					}

					outputStream.writeBytes("--" + boundary + "--\r\n");
					outputStream.flush();
					outputStream.close();

					// HTTP 응답 코드 확인
					int responseCode = connection.getResponseCode();
					if (responseCode == HttpURLConnection.HTTP_OK) {
						// 성공적으로 파일 전송한 경우
						logger.debug("Files uploaded successfully.");
					} else {
						// 파일 전송 실패한 경우
						logger.debug("Failed to upload files. Response Code: " + responseCode);
						logger.debug("Failed FL_ID = "+ FL_ID);
						fileTransferErrorCnt++;
						jObj.put("msg","fileSync실패. 서버상태를 확인해주십시오.");
						return jObj;
					}

					// 연결 종료
					connection.disconnect();

				}catch(Exception ex){
					logger.error(ex.toString());
					logger.debug("Error FL_ID = "+ FL_ID);
					fileTransferErrorCnt++;
					jObj.put("msg","fileSync실패. 서버상태를 확인해주십시오.");
					return jObj;
				}

			}// End For(서버별 전송)


			if(fileTransferErrorCnt == 0){
				configureService.updateSyncFileLogs(FL_ID);
			}else if(fileTransferErrorCnt >0){
				jObj.put("msg","fileSync실패. 서버상태를 확인해주십시오.");
				return jObj;
			}


		}// End For(FL_ID별 전송)


		// 다른서버에 요청보내기
		String myIpAddress = getMyIpAddress();
		List<String> TargetIpList = new ArrayList<>(SecureBoardServerIPList);
		TargetIpList.remove(myIpAddress);
		for (String ipAddress : TargetIpList) {
			sendPostRequest(ipAddress);
		}



		jObj.put("msg","이중화 파일 동기화 완료");
		return jObj;
	}

	public String getMyIpAddress() {
		try {
			Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
			while (networkInterfaces.hasMoreElements()) {
				NetworkInterface networkInterface = networkInterfaces.nextElement();
				Enumeration<InetAddress> inetAddresses = networkInterface.getInetAddresses();
				while (inetAddresses.hasMoreElements()) {
					InetAddress inetAddress = inetAddresses.nextElement();
					if (inetAddress instanceof Inet4Address && inetAddress.isSiteLocalAddress()) {
						return inetAddress.getHostAddress();
					}
				}
			}
		} catch (SocketException e) {
			e.printStackTrace();
		}
		return null;
	}

	public static void sendPostRequest(String ipAddress) {
		String url = "http://" + ipAddress + ":8080/SecureBoard/Configure/SyncDirectory";

		try {
			URL obj = new URL(url);
			HttpURLConnection conn = (HttpURLConnection) obj.openConnection();

			// POST 요청 설정
			conn.setRequestMethod("POST");

			// POST 요청 전송
			int responseCode = conn.getResponseCode();
			logger.debug("Response Code: " + responseCode);

			// 응답 읽기
			BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
			String inputLine;
			StringBuilder response = new StringBuilder();
			while ((inputLine = in.readLine()) != null) {
				response.append(inputLine);
			}
			in.close();

			// 응답 출력
			logger.debug("Response: " + response.toString());
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	
	@ResponseBody
	@RequestMapping(value="/Configure/updateDefaultAnalysisConfigure", method = RequestMethod.POST)
	public JSONObject updateDefaultAnalysisConfigure(HttpServletRequest req,@RequestBody HashMap<String,Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		HashMap<String,Object> dbObjParams = new HashMap<>();

		dbObjParams.put("ANALYSIS_MEMORY", (String) params.get("memorySize"));
		dbObjParams.put("JAVA_VERSION", (String) params.get("javaVersion"));
		dbObjParams.put("ENCODING", (String) params.get("encoding"));
		dbObjParams.put("FILE_CAPACITY", (String) params.get("fileCapacity"));

		configureService.updateDefaultAnalysisConfigure(dbObjParams);

		return new JSONObject();
	}

	@ResponseBody
	@RequestMapping(value = "/Configure/insertSuppressReason", method = RequestMethod.POST)
	public JSONObject insertSuppressRequestReason(HttpServletRequest req,@RequestBody HashMap<String,Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		HashMap<String,Object> dbObjParams = new HashMap<>();

		dbObjParams.put("SUPPRESS_REASON", (String) params.get("insertSuppressReason"));

		configureService.insertSuppressRequestReason(dbObjParams);

		return new JSONObject();
	}

	@ResponseBody
	@RequestMapping(value = "/Configure/selectSuppressReason", method = RequestMethod.POST)
	public JSONObject selectSuppressReason(HttpServletRequest req){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		JSONObject jObj = new JSONObject();

		List<HashMap<String,Object>> suppressReasonList = configureService.selectSuppressReason();

		jObj.put("result",suppressReasonList);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/Configure/deleteSuppressRequestReason", method = RequestMethod.POST)
	public JSONObject deleteSuppressRequestReason(HttpServletRequest req,@RequestBody HashMap<String,Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		HashMap<String,Object> dbObjParams = new HashMap<>();

		dbObjParams.put("TSR_ID", (String) params.get("TSR_ID"));

		configureService.deleteSuppressRequestReason(dbObjParams);

		return new JSONObject();
	}
//
//	@ResponseBody
//	@RequestMapping(value="/Configure/extensions")
//	public JSONObject getExtensions(HttpServletRequest req){
//
//		final JSONObject jObj = new JSONObject();
//
//		if(!CommonUtils.isAuthorizedUser(req)){
//			jObj.put("msg","세션 정보가 존재하지않습니다. 다시 로그인해주십시오.");
//			return jObj;
//		}
//
//		final List<HashMap<String,Object>> extensions = getAllExtensions();
//
//		jObj.put("data", extensions);
//
//		return jObj;
//	}
//
//	private List<HashMap<String,Object>> getAllExtensions(){
//
//		return configureService.getAllextensions()
//				.stream()
//				.distinct()
//				.collect(toList());
//
//	}
//
//	@ResponseBody
//	@RequestMapping(value = "/Configure/extensions",method = RequestMethod.POST)
//	public JSONObject handleExtensions(HttpServletRequest req,@RequestBody HashMap<String,Object> params){
//
//		final JSONObject jObj = new JSONObject();
//
//		try{
//
//			if(!CommonUtils.isAuthorizedUser(req)){
//				jObj.put("msg","세션 정보가 존재하지않습니다. 다시 로그인해주십시오.");
//				return jObj;
//			}
//			final String extension = ObjectUtils.toString(params.get("EXTENSION")).trim();
//
//			final String action = ObjectUtils.toString(params.get("ACTION")).trim();
//
//			actionHandler(extension,action,configureService::insertExtension,configureService::deleteExtension);
//
//			jObj.put("msg", "성공하였습니다.");
//		}catch (Exception e){
//			logger.error(e.toString());
//			jObj.put("msg", "오류가 발생했습니다. 자세한 내용은 로그를 확인해주세요.");
//		}
//
//		return jObj;
//
//	}
//
//	private void actionHandler(String extension, String action, Consumer<String> insertAction , Consumer<String> deleteAction){
//
//		switch (action.toLowerCase()){
//			case "insert":
//				insertAction.accept(extension);
//				break;
//			case "delete":
//				deleteAction.accept(extension);
//				break;
//		}
//	}
//
//	@ResponseBody
//	@RequestMapping(value="/Configure/changeStatus",method = RequestMethod.POST)
//	public JSONObject changeStatus(HttpServletRequest req,@RequestBody HashMap<String,Object> params){
//
//		final JSONObject jObj = new JSONObject();
//
//		try {
//
//			if (!CommonUtils.isAuthorizedUser(req)) {
//				jObj.put("msg", "세션 정보가 존재하지않습니다. 다시 로그인해주십시오.");
//				return jObj;
//			}
//
//			final String EXTENSION = ObjectUtils.toString(params.get("extension")).trim();
//			final String checkStatus = ObjectUtils.toString(params.get("checkStatus")).trim();
//			final String vulnerability = ObjectUtils.toString(params.get("vulnerability")).trim();
//
//			final HashMap<String,Object> dbObjParams = new HashMap<>();
//			dbObjParams.put("EXTENSION",EXTENSION);
//			dbObjParams.put("checkStatus",checkStatus);
//			dbObjParams.put("vulnerability",vulnerability);
//
//			configureService.changeStatus(dbObjParams);
//
//		}catch (Exception e){
//			logger.error(e.toString());
//			jObj.put("msg", "오류가 발생했습니다. 자세한 내용은 로그를 확인해주세요.");
//		}
//
//		return jObj;
//	}

	@ResponseBody
	@RequestMapping(value="/Configure/GetAllExtension",method = RequestMethod.POST)
	public JSONObject getAllExtension(HttpServletRequest req){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		List<HashMap<String,Object>> extensionList = configureService.getAllExtension();

		JSONObject jObj = new JSONObject();

		jObj.put("result",extensionList);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/InsertExtension",method = RequestMethod.POST)
	public JSONObject insertExtension(HttpServletRequest req,@RequestBody HashMap<String,Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String extension = ObjectUtils.toString(params.get("EXTENSION"));

		if(extension.isEmpty()){
			throw new RuntimeException("Invaild extnsion");
		}

		configureService.insertExtension(extension);

		JSONObject jObj = new JSONObject();
		jObj.put("result","success");

		return jObj;
	}


	@ResponseBody
	@RequestMapping(value="/Configure/deleteExtension",method = RequestMethod.POST)
	public JSONObject deleteExtension(HttpServletRequest req,@RequestBody HashMap<String,Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String TE_ID = ObjectUtils.toString(params.get("TE_ID"));

		if(TE_ID.isEmpty()){
			throw new RuntimeException("Invaild TE_ID");
		}

		configureService.deleteExtension(TE_ID);

		JSONObject jObj = new JSONObject();
		jObj.put("result","success");

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/getGlobalFilter")
	public JSONObject getGlobalFilter(HttpServletRequest req){

		if(!CommonUtils.isAuthorizedUser(req)){
			return null;
		}

		final JSONObject jObj = new JSONObject();
		jObj.put("globalFilterValue",configureService.getGlobalFilter());
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/Configure/updateGlobalFilter",method = RequestMethod.POST)
	public JSONObject updateGlobalFilter(HttpServletRequest req, @RequestBody HashMap<String,Object> params){

		if(!CommonUtils.isAuthorizedUser(req)){
			return null;
		}

		final String globalFilterConValue = ObjectUtils.toString(params.get("selectedGlobalFilterValue")).trim();
		configureService.updateGlobalFilter(globalFilterConValue);

		final JSONObject jObj = new JSONObject();
		return jObj;

	}


	@ResponseBody
	@RequestMapping(value="/Configure/selectAllAdmin",method = RequestMethod.GET)
	public JSONObject selectAllAdmin(HttpServletRequest req){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		List<HashMap<String,Object>> adminList = configureService.selectAdminList();

		JSONObject jObj = new JSONObject();

		jObj.put("result",adminList);
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/selectAdminIpList",method = RequestMethod.POST)
	public JSONObject selectAdminIpList(HttpServletRequest req,@RequestBody HashMap<String,Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String U_ID = ObjectUtils.toString(params.get("U_ID")).trim();

		List<String> adminIpList = configureService.selectAdminIpList(U_ID);

		JSONObject jObj = new JSONObject();

		jObj.put("result",adminIpList);
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/insertAdminIp",method = RequestMethod.POST)
	public JSONObject insertAdminIp(HttpServletRequest req,@RequestBody HashMap<String,Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String U_ID = ObjectUtils.toString(params.get("U_ID")).trim();
		String IP = ObjectUtils.toString(params.get("IP")).trim();

		HashMap<String,Object> dbObjparams = new HashMap<>();

		dbObjparams.put("U_ID",U_ID);
		dbObjparams.put("IP",IP);

		configureService.insertAdminIp(dbObjparams);

		JSONObject jObj = new JSONObject();

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/Configure/deleteAdminIp",method = RequestMethod.POST)
	public JSONObject deleteAdminIp(HttpServletRequest req,@RequestBody HashMap<String,Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String U_ID = ObjectUtils.toString(params.get("U_ID")).trim();
		String IP = ObjectUtils.toString(params.get("IP")).trim();

		HashMap<String,Object> dbObjparams = new HashMap<>();

		dbObjparams.put("U_ID",U_ID);
		dbObjparams.put("IP",IP);

		configureService.deleteAdminIp(dbObjparams);

		JSONObject jObj = new JSONObject();

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/searchAutomatedAnalysisHistory",method = RequestMethod.POST)
	public JSONObject searchAutomatedAnalysisHistory(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

		if(!CommonUtils.isAuthorizedUser(req)){
			return null;
		}

		// DB접근 객체 생성
		HashMap<String,Object> dbObjParams = new HashMap<>();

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

		// 검색 조건을 파라미터에 추가
		String csrNo = params.get("searchShellCsrNumber") != null ? params.get("searchShellCsrNumber").toString() : "";
		String analysisId = params.get("searchShellAnalysisId") != null ? params.get("searchShellAnalysisId").toString() : "";
		String userName = params.get("searchShellUserName") != null ? params.get("searchShellUserName").toString() : "";
		String responseCode = params.get("searchShellResponseCode") != null ? params.get("searchShellResponseCode").toString() : "";

		//	분석 날짜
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

		// 검색 조건을 이용하여 파라미터에 설정
		if (!csrNo.isEmpty()) dbObjParams.put("csrNo", csrNo);
		if (!analysisId.isEmpty()) dbObjParams.put("analysisId", analysisId);
		if (!userName.isEmpty()) dbObjParams.put("userName", userName);
		if (!responseCode.isEmpty()) dbObjParams.put("responseCode", responseCode);

		List<HashMap<String,Object>> historyList = configureService.getAutomatedAnalysisHistory(dbObjParams);
		int totCnt = configureService.getAutomatedAnalysisHistoryCnt(dbObjParams);

		// 결과를 JSON 객체로 변환
		JSONObject jObj = new JSONObject();
		jObj.put("draw",draw);
		jObj.put("recordsTotal", totCnt);
		jObj.put("recordsFiltered", totCnt);
		jObj.put("data",historyList);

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
		cal.add(Calendar.MONTH, -6);
		return ObjectUtils.toString(sdf.format(cal.getTime()));
	}

	@ResponseBody
	@RequestMapping(value="/Configure/getShellConfig",method = RequestMethod.GET)
	public JSONObject getShellConfig(HttpServletRequest req){

		if(!CommonUtils.isAuthorizedUser(req)){
			return null;
		}

		Map<String, Object> shellConfig = configureService.getShellConfig();

		JSONObject jObj = new JSONObject();
		jObj.put("shellConfig",shellConfig);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/updateShellConfig",method = RequestMethod.POST)
	public JSONObject updateShellConfig(HttpServletRequest req, @RequestBody HashMap<String,Object> params){

		if(!CommonUtils.isAuthorizedUser(req)){
			return null;
		}

		configureService.updateShellConfig(params);

		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/Configure/createShellConfigTxt",method = RequestMethod.GET)
	public JSONObject createShellConfigTxt(HttpServletRequest req){

		if(!CommonUtils.isAuthorizedUser(req)){
			return null;
		}

		Map<String, Object> shellConfig = configureService.getShellConfig();
		try{
			createShellConfigTxtFile(shellConfig); // 자기 서버 ConfigTxt만들기
			createShellConfigTxtFileRequest(); // 두 서버 ConfigTxt생성 요청 전송
		}catch (Exception e){
			logger.error("error createing ShellConfig txt File");
			return null;
		}

		return new JSONObject();

	}

	public void createShellConfigTxtFile(Map<String,Object> shellConfig){

		final String txtHomeDir = PropVO.SHELL_CONFIG_TXT;
		final String fileName = "config.txt";

		File dir = new File(txtHomeDir);
		File file = new File(txtHomeDir + File.separator + fileName);

		// 폴더가 없으면 생성
		if (!dir.exists()) {
			if (dir.mkdirs()) {
				logger.info("Directory created: " + txtHomeDir);
			} else {
				logger.error("Failed to create directory: " + txtHomeDir);
				return;
			}
		}

		// 파일 쓰기
		try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
			// 파일 내용 작성
			if (shellConfig.containsKey("FILE_CAPACITY")) {
				writer.write("FILESIZE=" + shellConfig.get("FILE_CAPACITY"));
				writer.newLine();
			}
			if (shellConfig.containsKey("TIME_LIMIT")) {
				writer.write("TIME=" + shellConfig.get("TIME_LIMIT"));
				writer.newLine();
			}
			System.out.println("File created/updated successfully at " + file.getAbsolutePath());
		} catch (IOException e) {
			logger.error("Error writing to file: " + file.getAbsolutePath(), e);
		}

	}

	//요청을 받으면 해당정보로 config.txt를 만드는 로직
	@ResponseBody
	@RequestMapping(value="/Configure/CreateShellConfigTxtByRequest",method = RequestMethod.POST)
	public JSONObject createShellConfigTxtByRequest(HttpServletRequest req){
		Map<String, Object> shellConfig = configureService.getShellConfig();
		try{
			createShellConfigTxtFile(shellConfig);
		}catch (Exception e){
			System.out.println("creating shell config txt by request failed...");
			return null;
		}

		return new JSONObject();
	}

	//양쪽 서버에 config.txt를 생성하는 Request를 넣는 메소드
	public void createShellConfigTxtFileRequest(){
		List<String> SecureBoardServerIPList = analysisRequestService.getSecureBoardIPList();

		// 두 서버 모두에 전송
		for(String SecureBoardServerIP : SecureBoardServerIPList){
			String configRequestUrl = "http://" + SecureBoardServerIP + ":8080/SecureBoard/Configure/CreateShellConfigTxtByRequest";
			try{
				// API 엔드포인트에 HTTP 연결 생성
				URL url = new URL(configRequestUrl);
				HttpURLConnection connection = (HttpURLConnection) url.openConnection();
				connection.setDoOutput(true);
				connection.setRequestMethod("POST");

				// HTTP 응답 코드 확인
				int responseCode = connection.getResponseCode();
				if (responseCode == HttpURLConnection.HTTP_OK) {
					// 성공적으로 파일 전송한 경우
					System.out.println("config.txt creating successfully.");
				} else {
					// 파일 전송 실패한 경우
					System.out.println("Failed to create config.txt . Response Code: " + responseCode);
				}

				// 연결 종료
				connection.disconnect();

			}catch (Exception e){
				System.out.println(e.toString());
			}
		}


		System.out.println("config txt requesting end...");
	}

	@ResponseBody
	@RequestMapping(value = "/Configure/insertShellLogsByRequest")
	public JSONObject insertShellLogsByRequest(@RequestBody HashMap<String, Object> params) {
		System.out.println("shell Logs inserting requested");
		System.out.println(params);

		JSONObject responseJson = new JSONObject();
		responseJson.put("params", params.toString());

		String userId = getStringParam(params, "USER_ID");
		String analysisId = getStringParam(params, "ANALYSIS_ID");
		String csrNo = getStringParam(params, "CSR_NO");

		if (isEmpty(userId)) {
			return createErrorResponse(responseJson, "userID must be not null");
		}
//		if (isEmpty(analysisId)) {
//			return createErrorResponse(responseJson, "ANALYSIS_ID must be not null");
//		}
		if (isEmpty(csrNo)) {
			return createErrorResponse(responseJson, "CSR_NO must be not null");
		}

		if (!configureService.isUserIdExist(userId)) {
			return createErrorResponse(responseJson, "userID is not exist");
		}

//		if (!configureService.isAnalysisIdExist(analysisId)) {
//			return createErrorResponse(responseJson, "analysisId is not exist");
//		}

		try {
			configureService.saveShellLogs(params);
			responseJson.put("result", "success");
		} catch (Exception e) {
			return createErrorResponse(responseJson, e.toString());
		}

		return responseJson;
	}

	private String getStringParam(HashMap<String, Object> params, String key) {
		return ObjectUtils.toString(params.get(key)).trim();
	}

	private boolean isEmpty(String value) {
		return value == null || value.isEmpty();
	}

	private JSONObject createErrorResponse(JSONObject json, String errorMessage) {
		json.put("result", "fail");
		json.put("error", errorMessage);
		return json;
	}

	@RequestMapping(value="/ShellLog")
	public String shellLog(HttpServletRequest req){
		return CommonUtils.getPage(req,"ShellLog");
	}

	@RequestMapping(value="/Configure/tomcatLogDownload",method = RequestMethod.POST)
	public void tomcatLogDownload(HttpServletResponse res){
		String tomcatLog = configureService.getTomcatLogFilePath();
		File fileName = new File(CommonUtils.getDecodeBase64(tomcatLog));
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


}
