package kr.co.tobenix.secureboard.web;

import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import com.warrenstrange.googleauth.GoogleAuthenticatorQRGenerator;
import kr.co.tobenix.crypto.cipher.ARIACipher;
import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.AccountService;
import kr.co.tobenix.secureboard.service.ConfigureService;
import kr.co.tobenix.secureboard.service.ProjectManagementsService;
import kr.co.tobenix.secureboard.service.SendMailService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import kr.co.tobenix.secureboard.util.LogUtil;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import kr.co.tobenix.secureboard.util.HttpUtil;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.*;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;

import static org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;

/**
 * @Description	계정관련 컨트롤러
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class AccountController {

	private final static Logger logger = Logger.getLogger(AccountController.class);

	public String getLoginSuccessUserID(){
		return ObjectUtils.toString(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).trim();
	}

	@Resource(name="accountService")
	private AccountService accountService;
	@Resource(name="configureService")
	private ConfigureService configureService;
	@Resource(name="projectManagementsService")
	private ProjectManagementsService projectManagementsService;

	@Autowired
	SendMailService sendMailService;

	@Autowired
	LogUtil logUtil;

	@Autowired
	AuthenticationSuccessHandler successHandler;
	@Autowired
	AuthenticationManager authenticationManager;
	@Autowired
	AuthenticationFailureHandler failureHandler;

	@RequestMapping(value = "/loginForm")
	public String LoginForm(HttpServletRequest req , HttpServletResponse res) {



		HttpSession session = req.getSession(); //세션가져오기
		String U_NAME = ObjectUtils.toString(session.getAttribute("userName")).trim(); // userName가져오기
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim(); // UserAuth가져오기

		if (!StringUtils.isEmpty(U_NAME)) {
			String redirectURL = "";

			if (userLevel.equals("0")) {
				redirectURL = "AnalysisResults";
			} else if (userLevel.equals("1")) {
				return "loginForm";
			} else if (userLevel.equals("2")) {
				redirectURL = "AnalysisResults";
			} else {
				redirectURL = "j_spring_security_logout";
			}

			return "redirect:/" + redirectURL;

		}

		return "loginForm";

	}

	@RequestMapping(value = "/SSOAdmin")
	public String SSOAdmin(HttpServletRequest req , HttpServletResponse res) {



		HttpSession session = req.getSession();
		String U_NAME = ObjectUtils.toString(session.getAttribute("userName")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

		if (!StringUtils.isEmpty(U_NAME)) {
			String redirectURL = "";

			if (userLevel.equals("0")) {
				redirectURL = "AnalysisResults";
			} else if (userLevel.equals("1")) {
				redirectURL = "loginForm";
			} else if (userLevel.equals("2")) {
				redirectURL = "AnalysisResults";
			} else {
				redirectURL = "j_spring_security_logout";
			}

			return "redirect:/" + redirectURL;

		}

		return "SSOAdmin";
	}



	@RequestMapping(value="/modificationPasswordForm")
	public String ModificationPasswordForm(HttpServletRequest req, Model model) {


		HashMap<String, Object> userInfo = accountService.getUserInfo(getLoginSuccessUserID());
		String userID = ObjectUtils.toString(userInfo.get("ID")).trim();
		String ISRESET = ObjectUtils.toString(userInfo.get("ISRESET")).trim();

		String dispReset = "N";

		if("Y".equals(ISRESET))
		{
			dispReset = "Y";
		}


		String dispAlert = "N";

		String userRegDate = accountService.getUserRegDate(userID);
		long diffDays = CommonUtils.diffOfDate(userRegDate);

		if (diffDays > 90) {
			dispAlert = "Y";
		}

		model.addAttribute("dispAlert", dispAlert);
		model.addAttribute("dispReset", dispReset);


		return "modificationPasswordForm";
	}

	@ResponseBody
	@RequestMapping(value="/modificationPassword", method=RequestMethod.POST)
	public JSONObject ModificationPassword(HttpServletRequest req, @RequestParam HashMap<String, Object> params){
		HttpSession session = req.getSession();
		String U_ID = ObjectUtils.toString(session.getAttribute("UID"));


		if (StringUtils.isEmpty(U_ID)) {
			return null;
		}

		String currPW = CommonUtils.getHashSHA256(ObjectUtils.toString(params.get("currPW")).trim());
		if (StringUtils.isEmpty(currPW)) {
			return null;
		}

		String userPW = CommonUtils.getHashSHA256(ObjectUtils.toString(params.get("userPW")).trim());
		if (StringUtils.isEmpty(userPW)) {
			return null;
		}

		String dbUserPW = ObjectUtils.toString(accountService.getUserPW(U_ID)).trim();


		JSONObject jObj = new JSONObject();
		if (!currPW.equals(dbUserPW)) {
			jObj.put("status", "unmatch");
		} else if(userPW.equals(dbUserPW)){
			jObj.put("status", "same");
		} else {
			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			dbObjParams.put("U_ID", U_ID);
			dbObjParams.put("PWD", userPW);
			accountService.updateUserPW(dbObjParams);

			accountService.updateUserAuth(dbObjParams);

			jObj.put("status", "OK");
		}
		return jObj;
	}


	@RequestMapping(value="/loginProcess", method={RequestMethod.POST,RequestMethod.GET})
	public String LoginProcess(HttpServletRequest req) {

		logger.info("=====> loginProcess start");
		HashMap<String, Object> userInfo = accountService.getUserInfo(getLoginSuccessUserID());
		String U_ID = ObjectUtils.toString(userInfo.get("UID")).trim();
		String userID = ObjectUtils.toString(userInfo.get("ID")).trim();
		String U_NAME = ObjectUtils.toString(userInfo.get("NAME")).trim();
		String U_TEAM = ObjectUtils.toString(userInfo.get("TEAM")).trim();
		String U_AUTH = ObjectUtils.toString(userInfo.get("AUTHLEVEL")).trim();
		String U_SSO = ObjectUtils.toString(userInfo.get("SSO")).trim();
		String ISRESET = ObjectUtils.toString(userInfo.get("ISRESET")).trim();
		String DATE = CommonUtils.getNowTimeStamp();
		logger.info("=====> getUSerInfo : " + userInfo);
		if("Y".equals(ISRESET))
		{
			HttpSession session = req.getSession();
			session.invalidate();
			session = req.getSession(true);
			session.setAttribute("UID", U_ID);
			return "forward:/modificationPasswordForm";
		}

		// 마지막 로그인시간 기록
		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.put("U_ID", U_ID);
		dbObjParams.put("DATE", DATE);
		accountService.updateUserLoginTime(dbObjParams);
		String userRegDate = accountService.getUserRegDate(userID);
		long diffDays = CommonUtils.diffOfDate(userRegDate);
		logger.info("=====> U_SSO : " + U_SSO);

		// SSO 사용자가 아니면 암호 만료일 관리
		if("N".equals(U_SSO)) {

			if (diffDays == -1) {
				return "redirect:/j_spring_security_logout";
			}

			if (diffDays > 90) {
				// 비밀번호 만료.
				HttpSession session = req.getSession();
				session.invalidate();
				session = req.getSession(true);
				session.setAttribute("UID", U_ID);
				return "forward:/modificationPasswordForm";
			}
		}





		HttpSession session = req.getSession();
		session.invalidate();
		session = req.getSession(true);
		session.setAttribute("UID", U_ID);
		session.setAttribute("userID", userID);
		session.setAttribute("userName", U_NAME);
		session.setAttribute("userTeam", U_TEAM);
		session.setAttribute("userLevel", U_AUTH);
		session.setAttribute("beforeExpiration", "false");

		if (U_SSO.equals("N") && diffDays > 83) {
			session.setAttribute("beforeExpiration", "true");
		}



		String redirectURL = "";

		// 권한별 초기페이지
		if (U_AUTH.equals("0")) {
			redirectURL = "AnalysisResults";
		} else if (U_AUTH.equals("1")) {
			redirectURL = "Statusboard";
		} else if (U_AUTH.equals("2")) {
			redirectURL = "AnalysisResults";
		} else {
			redirectURL = "j_spring_security_logout";
		}

		logger.info("=====> loginProcess end :" + redirectURL);


		// 로그인시, 로그 기록
		String TYPE = "LOGIN";
		String UID = ObjectUtils.toString(U_ID);
		String IP = req.getRemoteAddr();
		String TARGETUID = "";
		String CONTENT = "로그인 성공";
		logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);

		return "redirect:/" + redirectURL;
	}

	@RequestMapping(value="/logout")
	public String Logout(HttpServletRequest req) {
		//	return "logout";

		logger.info("=====> Logout Process start");

		return "forward:/";
	}

	@ResponseBody
	@RequestMapping(value="/createUser", method=RequestMethod.POST)
	public JSONObject CreateUser(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		String userID = ObjectUtils.toString(params.get("userID")).trim();
		if(StringUtils.isEmpty(userID)){ return null; }
		String userPW = ObjectUtils.toString(params.get("userPW")).trim();
		if(StringUtils.isEmpty(userPW)){ return null; }
		String userTeam = ObjectUtils.toString(params.get("userTeam")).trim();
		String userName = ObjectUtils.toString(params.get("userName")).trim();
		if(StringUtils.isEmpty(userName)){ return null; }
		String userAuth = ObjectUtils.toString(params.get("userAuth")).trim();
		if(StringUtils.isEmpty(userAuth)){ return null; }
		String userEmail = ObjectUtils.toString(params.get("userEmail")).trim();
		//if(StringUtils.isEmpty(userEmail)){ return null; }


		JSONObject jObj = new JSONObject();


//		if( !configureService.checkUserLimit() )
//		{
//			jObj.put("msg", "사용자 라이센스 초과.");
//			jObj.put("status", "fail");
//
//			return jObj;
//		}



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



			jObj.put("msg", "등록 완료되었습니다.");
			jObj.put("status", "ok");
		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/updateUser", method=RequestMethod.POST)
	public JSONObject updateUser(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		String userID = ObjectUtils.toString(params.get("userID")).trim();
		if(StringUtils.isEmpty(userID)){ return null; }

		String userEmail = ObjectUtils.toString(params.get("userEmail")).trim();
		if(StringUtils.isEmpty(userEmail)){ return null; }

		// 랜덤 비밀번호 생성
		String userPW = CommonUtils.getRamdomPassword(10);

		JSONObject jObj = new JSONObject();
		//	사용자 ID 검사
		int countUser = Integer.parseInt(ObjectUtils.toString(configureService.selectUser(userID)).trim());

		if(countUser == 0){
			jObj.put("msg", "비밀번호 초기화 대상 ID가 없습니다.");
			jObj.put("status", "fail");
		} else {



			try {
				String MANAGER_EMAIL = CommonUtils.filterFilePath(PropVO.MANAGER_EMAIL);

				// Email select
				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
				dbObjParams.put("ID", userID);

				String userDBEMail = accountService.selectUserEmail(dbObjParams);

				if( !userEmail.equals(userDBEMail) )
				{
					jObj.put("msg", "입력하신 Email과 회원정보에 등록된 Email이 일치 하지 않습니다.");
					jObj.put("status", "fail");
				}
				else
				{

					// Email 정보가 있으면 발송
					if( userDBEMail.trim().length() > 0 )
					{
						HashMap<String, Object> mailParams = new HashMap<String, Object>();
						mailParams.put("from", MANAGER_EMAIL);
						mailParams.put("to", userDBEMail);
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





			}
			catch (Exception ex)
			{
				logger.error(ex.toString());

				jObj.put("msg", "비밀번호 초기화 실패. 잠시후 다시 시도해 주십시요.");
				jObj.put("status", "fail");
			}



		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/getSessionTime", method=RequestMethod.POST)
	public JSONObject getSessionTime(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){


		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }


		// 세션을 얻어옵니다.
		HttpSession session = req.getSession();

		// 세션 시간 계산
		long sessionTime = session.getLastAccessedTime();
		long systemTime = System.currentTimeMillis();
		long minusTime = (systemTime - sessionTime) / 1000;

		JSONObject jObj = new JSONObject();
		jObj.put("result", minusTime);

		return jObj;

	}

	@ResponseBody
	@RequestMapping(value="/SSOLogin", method=RequestMethod.POST)
	public JSONObject SSOLogin(HttpServletRequest req, @RequestBody HashMap<String, Object> params){

		String redirectURL = "";
		JSONObject jObj = new JSONObject();

		String userID = ObjectUtils.toString(params.get("userID")).trim();
		if (StringUtils.isEmpty(userID)) {
			jObj.put("status", "[SSO] 사용자 ID 누락");

			return jObj;
		}



		try {


			logger.info("[SSO] 사용자 정보 Select : " + userID);

			// 기존 사용자 정보 Select
			HashMap<String, Object> userInfo = accountService.getUserInfo(userID);

			String SU_ID = "";
			String SuserID = "";
			String SU_NAME = "";
			String SU_TEAM = "";
			String SU_AUTH = "";
			String SU_EMAIL = "";

			if (userInfo != null) {
				SU_ID = ObjectUtils.toString(userInfo.get("UID")).trim();
				SuserID = ObjectUtils.toString(userInfo.get("ID")).trim();
				SU_NAME = ObjectUtils.toString(userInfo.get("NAME")).trim();
				SU_TEAM = ObjectUtils.toString(userInfo.get("TEAM")).trim();
				SU_AUTH = ObjectUtils.toString(userInfo.get("AUTHLEVEL")).trim();
				SU_EMAIL = ObjectUtils.toString(userInfo.get("EMAIL")).trim();

				logger.info("[SSO] 사용자 정보 Select Success (AUTHLEVEL): " + SU_AUTH);

				HttpSession session = req.getSession();
				session.invalidate();
				session = req.getSession(true);
				session.setAttribute("UID", SU_ID);
				session.setAttribute("userID", SuserID);
				session.setAttribute("userName", SU_NAME);
				session.setAttribute("userTeam", SU_TEAM);
				session.setAttribute("userLevel", SU_AUTH);
				session.setAttribute("beforeExpiration", "false");
				//라스트 로그인 타임 기록 시작
				logger.info("Recoding LastLoginTime start..........");
				HashMap<String,Object> lastLoginTimeMap = new HashMap<String,Object>();
				lastLoginTimeMap.put("U_ID", SU_ID);
				logger.info("Recoding LastLoginTime U_ID :"+SU_ID);
				String DATE = CommonUtils.getNowTimeStamp();
				lastLoginTimeMap.put("DATE", DATE);
				logger.info("Recoding LAstLoginTime DATE :"+DATE);
				accountService.updateUserLoginTime(lastLoginTimeMap);
				logger.info("Recoding LastLoginTime end..........");


				UsernamePasswordAuthenticationToken token = new UsernamePasswordAuthenticationToken(SuserID, "96149C0F-C92A-4DED-8949-3D32BD05E2FB");
				token.setDetails(new WebAuthenticationDetails(req));
				Authentication auth = null;
				try {
					auth = authenticationManager.authenticate(token);


					SecurityContext securityContext = SecurityContextHolder.getContext();
					securityContext.setAuthentication(auth);

					session.setAttribute(SPRING_SECURITY_CONTEXT_KEY, securityContext);


					// 8.업무시스템 페이지 호출(세션 페이지 또는 메인페이지 지정)  --> 업무시스템에 맞게 URL 수정!


					// 권한별 초기페이지
					if (SU_AUTH.equals("0")) {
						redirectURL = "AnalysisResults";
					} else if (SU_AUTH.equals("1")) {
						redirectURL = "Statusboard";
					} else if (SU_AUTH.equals("2")) {
						redirectURL = "AnalysisResults";
					} else {
						redirectURL = "j_spring_security_logout";
					}

					jObj.put("status", redirectURL);

					// 로그인시, 로그 기록
					String TYPE = "LOGIN";
					String UID = ObjectUtils.toString(SU_ID);
					String TARGETUID = "";
					String CONTENT = "로그인 성공";
					String IP = req.getRemoteAddr();
					logUtil.saveLog(TYPE,UID,TARGETUID,CONTENT,IP);


				} catch (AuthenticationException e) {

					jObj.put("status", "[SSO] 사용자 정보 Select Success 후 인증 처리 실패");

					logger.info("[SSO] 사용자 정보 Select Success 후 인증 처리 실패 : " + e.toString());

				}

			} else {

				logger.info("[SSO] 사용자 정보 Select Fail : " + userID);

				// 등록된 사용자가 아니면 Login 페이지로 이동
				jObj.put("status", "[SSO] 사용자 정보 조회 실패");
			}
		} catch (Exception ex) {
			StringWriter sw = new StringWriter();
			PrintWriter pw = new PrintWriter(sw);

			pw.append("++++++++++++++++++++ LoginForm\n");
			ex.printStackTrace(pw);
			pw.append("-------------------- Finish printing trace");
			logger.error(sw.toString());

			jObj.put("status", "[SSO] " + ex.toString());
		}


		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/SSOCheckAuth", method=RequestMethod.POST)
	public JSONObject SSOCheckAuth(HttpServletRequest req, @RequestParam HashMap<String, Object> params){

		JSONObject jObj = new JSONObject();

		String userID = ObjectUtils.toString(params.get("userID")).trim();
		if (StringUtils.isEmpty(userID)) {
			jObj.put("status", "[SSO] 사용자 ID 누락");

			return jObj;
		}



		try {


			logger.info("[SSO] 사용자 정보 Select : " + userID);

			// 기존 사용자 정보 Select
			HashMap<String, Object> userInfo = accountService.getUserInfo(userID);

			String SU_ID = "";
			String SuserID = "";
			String SU_NAME = "";
			String SU_TEAM = "";
			String SU_AUTH = "";
			String SU_EMAIL = "";

			if (userInfo != null) {
				SU_ID = ObjectUtils.toString(userInfo.get("UID")).trim();
				SuserID = ObjectUtils.toString(userInfo.get("ID")).trim();
				SU_NAME = ObjectUtils.toString(userInfo.get("NAME")).trim();
				SU_TEAM = ObjectUtils.toString(userInfo.get("TEAM")).trim();
				SU_AUTH = ObjectUtils.toString(userInfo.get("AUTHLEVEL")).trim();
				SU_EMAIL = ObjectUtils.toString(userInfo.get("EMAIL")).trim();

				logger.info("[SSO] 사용자 정보 Select Success (AUTHLEVEL): " + SU_AUTH);

				jObj.put("status", SU_AUTH);

			} else {

				logger.info("[SSO] 사용자 정보 Select Fail : " + userID);

				// 등록된 사용자가 아니면 Login 페이지로 이동
				jObj.put("status", "[SSO] 사용자 정보 조회 실패");
			}
		} catch (Exception ex) {
			StringWriter sw = new StringWriter();
			PrintWriter pw = new PrintWriter(sw);

			pw.append("++++++++++++++++++++ LoginForm\n");
			ex.printStackTrace(pw);
			pw.append("-------------------- Finish printing trace");
			logger.error(sw.toString());

			jObj.put("status", "[SSO] " + ex.toString());
		}


		return jObj;
	}


	@ResponseBody
	@RequestMapping(value="/selectLicense", method=RequestMethod.POST)
	public JSONObject selectLicense(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null; }

//		String MANAGEMENT_USERLIMIT = CommonUtils.filterFilePath(PropVO.MANAGEMENT_USERLIMIT);
		String MANAGEMENT_USERLIMIT = accountService.getUserLimit();

		//	U_ID
		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
		String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();


		HashMap<String, Object> LicenseInfo = new HashMap<>();

		JSONObject jObj = new JSONObject();

		try
		{
			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			//logger.info("MANAGEMENT_USERLIMIT : " + MANAGEMENT_USERLIMIT);

			String userLimitStr = cipher.decryptString(MANAGEMENT_USERLIMIT);

			LicenseInfo = accountService.getLicenseInfo(userLimitStr);

			jObj.put("result", "true");
			jObj.put("data", LicenseInfo);


		}
		catch (Exception ex)
		{
			logger.error(ex.toString());
			StringWriter sw = new StringWriter();
			PrintWriter pw = new PrintWriter(sw);

			pw.append("+++Start printing trace:\n");
			ex.printStackTrace(pw);
			pw.append("---Finish printing trace");
			logger.error(sw.toString());

			jObj.put("result", "false");
		}



		return jObj;
	}

	@ResponseBody
	@RequestMapping(value = "/checkForMOtp",method = RequestMethod.POST)
	public JSONObject checkForMOtp(HttpServletRequest req, @RequestParam HashMap<String,Object> params){

		final String id = ObjectUtils.toString(params.get("id")).trim();
		final String pwd = ObjectUtils.toString(params.get("pwd")).trim();

		if(id.isEmpty() || pwd.isEmpty()){
			return null;
		}

		JSONObject jObj = new JSONObject();

		final HashMap<String,Object> userInfo = accountService.getUserInfo(id);

		if(userInfo == null){
			jObj.put("msg","계정이 존재하지않습니다.");
			return jObj;
		}

		final String expectedPwd = ObjectUtils.toString( userInfo.get("PWD")).trim();
		if(expectedPwd.equalsIgnoreCase( CommonUtils.getHashSHA256(pwd) )){
			jObj.put("status","ok");
		}else {
			jObj.put("msg","아이디 비밀번호가 올바르지 않습니다.");
		}

		// 세션에 사용자 아이디 저장
		HttpSession session = req.getSession();
		session.setAttribute("userId", id);

		return jObj;
	}

	public GoogleAuthenticatorKey generateSecretKey(){
		GoogleAuthenticator googleAuthenticator = new GoogleAuthenticator();
		GoogleAuthenticatorKey key = googleAuthenticator.createCredentials();
		return key;
	}

	public String getQRBarcodeURL(String user, String host, String secret) throws UnsupportedEncodingException {
		String issuer = URLEncoder.encode(host, "UTF-8").replace("+", "%20");
		String accountName = URLEncoder.encode(user, "UTF-8").replace("+", "%20");
		String otpauthURL = String.format("otpauth://totp/%s:%s?secret=%s&issuer=%s",
				issuer, accountName, secret, issuer);
		return otpauthURL;
	}

	public byte[] generateQRCodeImage(String barcodeText) throws WriterException, IOException {
		QRCodeWriter barcodeWriter = new QRCodeWriter();
		BitMatrix bitMatrix = barcodeWriter.encode(barcodeText, BarcodeFormat.QR_CODE, 200, 200);
		ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
		MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);
		return pngOutputStream.toByteArray();
	}

	public boolean authorize(String secretKey, int verificationCode) {
		GoogleAuthenticator gAuth = new GoogleAuthenticator();
		return gAuth.authorize(secretKey, verificationCode);
	}

	@ResponseBody
	@RequestMapping(value = "/verifyOtp", method = RequestMethod.POST)
	public String verifyOtp(@RequestParam("otpCode") int otpCode, HttpSession session) {
		String userId = (String) session.getAttribute("userId");
		if (userId == null) {
			return "sessionExpired";
		}

//		<!-- 테스트기간에만 운영 -->
		if( PropVO.MOTP_MASTER_KEY.equals( String.valueOf(otpCode) )){
			session.setAttribute("isAuthenticated", true);
			return "success";
		}
//		<!-- 테스트기간에만 운영 -->

		// 해당 사용자의 모든 비밀 키 가져오기
		List<String> secretKeys = accountService.getUserSecretKeys(userId);

		boolean isCodeValid = false;
		GoogleAuthenticator gAuth = new GoogleAuthenticator();
		for (String secretKey : secretKeys) {
			if (gAuth.authorize(secretKey, otpCode)) {
				isCodeValid = true;
				break;
			}
		}

		if (isCodeValid) {
			// 로그인 성공 처리
			session.setAttribute("isAuthenticated", true);
			return "success";
		} else {
			return "failure";
		}
	}

	@ResponseBody
	@RequestMapping(value = "/addSecretKey", method = RequestMethod.POST)
	public JSONObject addSecretKey(HttpServletRequest req) throws IOException, WriterException {
		HttpSession session = req.getSession();
		String userId = (String) session.getAttribute("userId");

		if (userId == null) {
			JSONObject jObj = new JSONObject();
			jObj.put("msg", "세션이 만료되었습니다. 다시 로그인해주세요.");
			return jObj;
		}

		// 비밀 키 생성
		GoogleAuthenticator gAuth = new GoogleAuthenticator();
		GoogleAuthenticatorKey key = gAuth.createCredentials();
		String secret = key.getKey();

		// 비밀 키를 데이터베이스에 저장
		HashMap<String,Object> dbObjparams = new HashMap<>();
		dbObjparams.put("userId",userId);
		dbObjparams.put("secret",secret);
		accountService.saveUserSecretKey(dbObjparams);

		// QR 코드 URL 생성
		String host = "SecureBoard";
		String qrCodeUrl = getQRBarcodeURL(userId, host, secret);

		// QR 코드 이미지 생성
		byte[] qrCodeImage = generateQRCodeImage(qrCodeUrl);
		String qrCodeBase64 = Base64.getEncoder().encodeToString(qrCodeImage);

		JSONObject jObj = new JSONObject();
		jObj.put("qrCodeImage", qrCodeBase64);

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/checkUserActive",method = RequestMethod.POST)
	public JSONObject checkUserActive(@RequestParam HashMap<String,Object> params){

		JSONObject jObj = new JSONObject();

		String userId = ObjectUtils.toString(params.get("userId"));

		HashMap<String,Object> userInfo = accountService.checkUserActive(userId);

		if(userInfo == null ){
			jObj.put("result","NE");
			return jObj;
		}

		if("N".equals( ObjectUtils.toString(userInfo.get("U_USEYN")).trim() )){
			jObj.put("result","N");
			return jObj;
		}

		jObj.put("result","Y");
		return jObj;


	}



}
