package kr.co.tobenix.secureboard.web;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import kr.co.tobenix.crypto.cipher.ARIACipher;
import kr.co.tobenix.secureboard.core.fortifySCA.RunProcessSCA;
import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.AnalysisRequestService;
import kr.co.tobenix.secureboard.service.AnalysisResultsDetailService;
import kr.co.tobenix.secureboard.service.PlugInService;
import kr.co.tobenix.secureboard.util.CommonUtils;

import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import java.io.File;
import java.io.IOException;
import java.net.URLDecoder;
import java.security.InvalidKeyException;
import java.text.SimpleDateFormat;
import java.util.*;

@Controller
public class PlugInController {

	private final static Logger logger = Logger.getLogger(PlugInController.class);

	private String SECUREBOARD_MANAGEMENT_ADDRESS = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_ADDRESS);
	private String SECUREBOARD_MANAGEMENT_PORT = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_PORT);
	private String MANAGEMENT_PLUGINBASEDIR = CommonUtils.filterFilePath(PropVO.SECUREBOARD_MANAGEMENT_PLUGINBASEDIR);

	@Resource(name="analysisRequestService")
	private AnalysisRequestService analysisRequestService;

	@Resource(name="analysisResultsDetailService")
	private AnalysisResultsDetailService analysisResultsDetailService;

	@Resource(name="plugInService")
	private PlugInService plugInService;

	public File returnWorkPath(String rootDir, String BuildID){
		Date nowDateTime = new Date();

		SimpleDateFormat dateSdf = new SimpleDateFormat("yyyy_MM_dd");
		String nowDate = dateSdf.format(nowDateTime);

		SimpleDateFormat timeSdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
		String nowTime = timeSdf.format(nowDateTime);

		File M_BASEDIR = new File(CommonUtils.filterFilePath(rootDir), BuildID);
		File Temp_WORKDIR = new File(M_BASEDIR, nowDate);
		File New_WORKDIR = new File(Temp_WORKDIR, nowTime);

		return New_WORKDIR;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/SessionHeartBeat", method=RequestMethod.POST)
	public JSONObject SessionHeartBeat(HttpServletRequest req){
		JSONObject jObj = new JSONObject();
		jObj.put("SessionHeartBeat", "OK");
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/UserCheck", method=RequestMethod.POST)
	public JSONObject UserCheck(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		JSONObject jObj = new JSONObject();
		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			String encData = cipher.decryptString(ObjectUtils.toString(params.get("encData")).trim());
			if( !StringUtils.isEmpty(encData)){
				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);

				String userID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userID")).trim(), "UTF-8");
				String userPWD = CommonUtils.getHashSHA256(URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userPWD")).trim(), "UTF-8"));

				//logger.info("===>userID : " + userID);


				String isExistUser = ObjectUtils.toString(plugInService.isExistUser(userID)).trim();
				if(isExistUser.equals("1")){
					String getUserPWD = ObjectUtils.toString(plugInService.getUserPWD(userID)).trim();

					//logger.info("===>userPWD : [" + userPWD.length() + "][" + userPWD + "]");
					//logger.info("===>userPWD DB: [" + getUserPWD.length() + "][" + getUserPWD + "]");
					//logger.info("===>userPWD Compare: [" + userPWD.equals(getUserPWD) + "]");

					if(userPWD.equals(getUserPWD)){
						jObj.put("Status", "OK");
						jObj.put("U_AUTH", plugInService.selectPermission(userID));
					} else {
						jObj.put("Status", "Fail");
					}


					///////////////////////////////////
					// 부산은행 - 2020/06/17
					// ID만 검사 하는 것으로 변경
					//jObj.put("Status", "OK");
					//jObj.put("U_AUTH", plugInService.selectPermission(userID));
				} else {
					jObj.put("Status", "Fail");
				}
			} else {
				jObj.put("Status", "Fail");
			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}

		//logger.info("===>RETURN: " + jObj);


		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/UserCheckVSCode", method=RequestMethod.POST)
	public JSONObject UserCheckVSCode(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		JSONObject jObj = new JSONObject();
		try {

			String userID = ObjectUtils.toString(params.get("userID")).trim();
			String userPWD = CommonUtils.getHashSHA256(URLDecoder.decode(ObjectUtils.toString(params.get("userPWD")).trim(), "UTF-8"));

			if( !StringUtils.isEmpty(userID)){

				String isExistUser = ObjectUtils.toString(plugInService.isExistUser(userID)).trim();
				if(isExistUser.equals("1")){
					String getUserPWD = ObjectUtils.toString(plugInService.getUserPWD(userID)).trim();

//					logger.info("===>userPWD : [" + userPWD.length() + "][" + userPWD + "]");
//					logger.info("===>userPWD DB: [" + getUserPWD.length() + "][" + getUserPWD + "]");
//					logger.info("===>userPWD Compare: [" + userPWD.equals(getUserPWD) + "]");

					if(userPWD.equals(getUserPWD)){
						jObj.put("Status", "OK");
						jObj.put("U_AUTH", plugInService.selectPermission(userID));
					} else {
						jObj.put("Status", "Fail");
					}

				} else {
					jObj.put("Status", "Fail");
				}
			} else {
				jObj.put("Status", "Fail");
			}
		} catch (Exception e) {
			logger.error(e.getMessage());
		}

		//logger.info("===>RETURN: " + jObj);


		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/UserPassword", method=RequestMethod.POST)
	public JSONObject UserPassword(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		JSONObject jObj = new JSONObject();
		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			String encData = cipher.decryptString(ObjectUtils.toString(params.get("encData")).trim());
			if( !StringUtils.isEmpty(encData)){
				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);

				String userID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userID")).trim(), "UTF-8");
				String userPWD = CommonUtils.getHashSHA256(URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userPWD")).trim(), "UTF-8"));

				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
				dbObjParams.put("userID", userID);
				dbObjParams.put("userPWD", userPWD);
				plugInService.updateUserPW(dbObjParams);

				jObj.put("Status", "OK");

			} else {
				jObj.put("Status", "Fail");
			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}
		return jObj;
	}


	//
	@ResponseBody
	@RequestMapping(value="/PlugIn/UserExpiredCheck", method=RequestMethod.POST)
	public JSONObject UserExpiredCheck(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		JSONObject jObj = null;

		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			String encData = cipher.decryptString(ObjectUtils.toString(params.get("encData")).trim());
			if( !StringUtils.isEmpty(encData)){
				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);

				String userID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userID")).trim(), "UTF-8");
				HashMap<String, Object> userInfo = plugInService.getUserRegDate(userID);
				String U_SSO = ObjectUtils.toString(userInfo.get("SSO")).trim();
				String userRegDate = ObjectUtils.toString(userInfo.get("REGDATE")).trim();
				long diffDays = CommonUtils.diffOfDate(userRegDate);
				if(diffDays == -1){ return null; }

				jObj = new JSONObject();

				// sso 연동이 아닐 경우 비밀번호 만료일 체크
				if(U_SSO.equals("N")) {
					if(diffDays > 90){
						//	비밀번호 만료.
						jObj.put("Status", "expired");
					} else if(diffDays > 83){
						//	비밀번호 만료 7일 전.
						jObj.put("Status", "beforeExpiration");
					} else {
						jObj.put("Status", "OK");
					}
				} else {
					jObj.put("Status", "OK");
				}
			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}


	@ResponseBody
	@RequestMapping(value="/PlugIn/VersionCheck", method=RequestMethod.POST)
	public JSONObject VersionCheck(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		final String PlugIn_Version = "1.0.1";

		JSONObject jObj = null;
		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			String encData = cipher.decryptString(ObjectUtils.toString(params.get("encData")).trim());
			if( !StringUtils.isEmpty(encData)){
				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);
				if(PlugIn_Version.equals(URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("version")).trim(), "UTF-8"))){
					jObj = new JSONObject();
					jObj.put("Status", "OK");
				}
			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/AnalysisRequest", method=RequestMethod.POST)
	public JSONObject PlugInAnalysisRequest(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		JSONObject jObj = new JSONObject();
		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			String encData = cipher.decryptString(ObjectUtils.toString(params.get("encData")).trim());
			if( !StringUtils.isEmpty(encData)){
				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);
				int currentPageNo = 1;
				if( !StringUtils.isEmpty(URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("currentPageNo")).trim(), "UTF-8"))){
					currentPageNo = Integer.parseInt(URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("currentPageNo")).trim(), "UTF-8"));
				}
				PaginationInfo paginationInfo = new PaginationInfo();
				paginationInfo.setCurrentPageNo(currentPageNo);
				paginationInfo.setRecordCountPerPage(10);
				paginationInfo.setPageSize(5);

				String userID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userID")).trim(), "UTF-8");
				dbObjParams.put("userID", userID);

				String searchFortifyTitle = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("fortifyTitle")).trim(), "UTF-8");
				if( !StringUtils.isEmpty(searchFortifyTitle)){
					dbObjParams.put("searchFortifyTitle", searchFortifyTitle);
				}

				int totalRecord = plugInService.selectPlugInFortifyIDListCnt(dbObjParams);
				paginationInfo.setTotalRecordCount(totalRecord);
				int cntPerPage = paginationInfo.getRecordCountPerPage();
				int lastIndex = totalRecord - (cntPerPage * (currentPageNo - 1));
				int firstIndex = lastIndex - cntPerPage + 1;
				if(firstIndex < 0){firstIndex = 1;}

				dbObjParams.put("firstIndex", firstIndex);
				dbObjParams.put("lastIndex", lastIndex);
				JSONArray resultList = plugInService.selectPlugInFortifyIDList(dbObjParams);

				jObj.put("totalRecord", totalRecord);
				jObj.put("resultList", resultList.toJSONString());
			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/RequestAnalysisFileUpload", method=RequestMethod.POST)
	public JSONObject PlugInRequestAnalysisFileUpload(MultipartHttpServletRequest req){
		JSONObject jObj = null;

		logger.debug("Success Call File Upload Service");

		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");
			logger.debug("Before Parameter Parsing");
			String encData = cipher.decryptString(ObjectUtils.toString(req.getParameter("encData")).trim());
			logger.debug("After Parameter Parsing");
			if(StringUtils.isEmpty(encData)){ return null; }
			else {
				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);
				String radioBtnType = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("radioBtnType")).trim(), "UTF-8");
				logger.debug("Radio Btn Type : " + radioBtnType);
				//	빌드 아이디
				String B_BUILDID = null;
				//	빌드 제목
				String B_TITLE = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("fortifyTitle")).trim(), "UTF-8");
				logger.debug("Title : " + B_TITLE);
				//	빌드 타입(0:일반, 1:전수, 2:긴급)
				String B_BUILDTYPE = "0";
				//	U_ID
				String userID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userID")).trim(), "UTF-8");
				String U_ID = ObjectUtils.toString(plugInService.getUserU_ID(userID)).trim();
				logger.debug("userID : " + userID);

				String PROJECT_ID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("projectId")).trim(), "UTF-8");
				logger.debug("projectId: " + PROJECT_ID);

				//	플러그인
				//	Fortify ID 신규생성
				if(radioBtnType.equals("createFortifyID")){
					logger.debug("Create Mode");
					B_BUILDID = CommonUtils.getRandomString();

					HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
					dbObjParams.clear();
					dbObjParams.put("B_BUILDID", B_BUILDID);
					dbObjParams.put("B_TITLE", B_TITLE);
					dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
					dbObjParams.put("U_ID", U_ID);
					dbObjParams.put("PROJECT_ID", PROJECT_ID);
					analysisRequestService.insertBuildID(dbObjParams);
				}
				//	기존 Fortify ID 이용
				else if(radioBtnType.equals("selectFortifyID")){
					logger.debug("Modify Mode");
					B_BUILDID = CommonUtils.filterXSS(URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("fortifyID")).trim(), "UTF-8"));
				}

				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
				MultipartFile zipFile = req.getFile("zipFile");
				logger.debug("Before Get Filename");
				String zipFileName = CommonUtils.filterFilePath(zipFile.getOriginalFilename());
				logger.debug("After Get Filename");

				File New_WORKDIR = returnWorkPath(MANAGEMENT_PLUGINBASEDIR, B_BUILDID);
				logger.debug("Work Directory : " + New_WORKDIR);
				boolean resultMkdirs = New_WORKDIR.mkdirs();
				if(resultMkdirs){
					File saveFile = new File(New_WORKDIR, zipFileName);
					try {
						zipFile.transferTo(saveFile);
					} catch (IllegalStateException e) {
						logger.error(e.getMessage());
					} catch (IOException e) {
						logger.error(e.getMessage());
					}
					logger.debug("File Check ...");

					if(saveFile.exists()){
						logger.debug("There is file");
						dbObjParams.put("B_BUILDID", B_BUILDID);
						HashMap<String, Object> resultMap = analysisRequestService.selectBID(dbObjParams);
						String B_ID = ObjectUtils.toString(resultMap.get("B_ID")).trim();
						String FL_FPATH = ObjectUtils.toString(saveFile).trim();
						//	-- 분석유형 (0:WEB, 1: Eclipse Plug-In, 2: Android Plug-In)
						String FL_ANALYSISTYPE = "1";

						final HashMap<String, Object> params = new HashMap<String, Object>();
						params.put("U_ID", U_ID);
						params.put("B_ID", B_ID);
						params.put("B_BUILDID", B_BUILDID);
						params.put("B_BUILDTYPE", B_BUILDTYPE);
						params.put("FL_FPATH", FL_FPATH);
						params.put("FL_ANALYSISTYPE", FL_ANALYSISTYPE);
						params.put("PROJECT_ID", PROJECT_ID);

						//	00: 분석 요청 중, insertFPRListAnalysisRequest DB 입력
						HashMap<String, Object> result = analysisRequestService.insertFPRListAnalysisRequest(params);
						String FL_ID = ObjectUtils.toString(result.get("FL_ID")).trim();
						params.put("FL_ID", FL_ID);

						logger.debug("Before Run Process");

						RunProcessSCA runSCA = new RunProcessSCA();

						// 현재 Visual Studio 플러그인이 없으므로 값 고려없이 C프로그램명, C업무그룹명 값을 "99" (해당하지않는값) 로 처리
						runSCA.AnalysisSCA(B_BUILDTYPE, FL_FPATH, FL_ANALYSISTYPE, U_ID, B_ID, B_BUILDID, FL_ID, PROJECT_ID,"", "99", "99");

						logger.debug("After Run Process");

//						String SECUREBOARD_IP = null;
//						String SECUREBOARD_PORT = null;
//						try {
//							SECUREBOARD_IP = ObjectUtils.toString(InetAddress.getLocalHost().getHostAddress()).trim();
//							SECUREBOARD_PORT = ObjectUtils.toString(req.getServerPort()).trim();
//						} catch (UnknownHostException e) {
//							logger.error(e.getMessage());
//						}
						String URL = "http://"+ SECUREBOARD_MANAGEMENT_ADDRESS +":"+ SECUREBOARD_MANAGEMENT_PORT +"/SecureBoard/PlugIn/AnalysisResultsDetail/"+ FL_ID;

						jObj = new JSONObject();
						jObj.put("Status", "OK");
						jObj.put("URL", URL);
					}
				}
			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/RequestAnalysisFileUploadVSCode", method=RequestMethod.POST)
	public JSONObject PlugInRequestAnalysisFileUploadVSCode(MultipartHttpServletRequest req){
		JSONObject jObj = null;

		logger.debug("Success Call File Upload Service");

		try {
			String radioBtnType = ObjectUtils.toString(req.getParameter("radioBtnType")).trim();
			String B_TITLE = ObjectUtils.toString(req.getParameter("fortifyTitle")).trim();
			String userID = ObjectUtils.toString(req.getParameter("userID")).trim();
			String PROJECT_ID = ObjectUtils.toString(req.getParameter("projectId")).trim();

			logger.debug("Radio Btn Type : " + radioBtnType);
			//	빌드 아이디
			String B_BUILDID = null;
			//	빌드 제목
			logger.debug("Title : " + B_TITLE);
			//	빌드 타입(0:일반, 1:전수, 2:긴급)
			String B_BUILDTYPE = "0";
			//	U_ID
			String U_ID = ObjectUtils.toString(plugInService.getUserU_ID(userID)).trim();
			logger.debug("userID : " + userID);
			logger.debug("projectId: " + PROJECT_ID);

			//	플러그인
			//	Fortify ID 신규생성
			if(radioBtnType.equals("createFortifyID")){
				logger.debug("Create Mode");
				B_BUILDID = CommonUtils.getRandomString();

				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
				dbObjParams.clear();
				dbObjParams.put("B_BUILDID", B_BUILDID);
				dbObjParams.put("B_TITLE", B_TITLE);
				dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
				dbObjParams.put("U_ID", U_ID);
				dbObjParams.put("PROJECT_ID", PROJECT_ID);
				analysisRequestService.insertBuildID(dbObjParams);
			}
			//	기존 Fortify ID 이용
			else if(radioBtnType.equals("selectFortifyID")){
				logger.debug("Modify Mode");
				B_BUILDID = CommonUtils.filterXSS(ObjectUtils.toString(req.getParameter("fortifyID")).trim());
			}

			HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
			MultipartFile zipFile = req.getFile("zipFile");
			logger.debug("Before Get Filename");
			String zipFileName = CommonUtils.filterFilePath(zipFile.getOriginalFilename());
			logger.debug("After Get Filename");

			File New_WORKDIR = returnWorkPath(MANAGEMENT_PLUGINBASEDIR, B_BUILDID);
			logger.debug("Work Directory : " + New_WORKDIR);
			boolean resultMkdirs = New_WORKDIR.mkdirs();
			if(resultMkdirs){
				File saveFile = new File(New_WORKDIR, zipFileName);
				try {
					zipFile.transferTo(saveFile);
				} catch (IllegalStateException e) {
					logger.error(e.getMessage());
				} catch (IOException e) {
					logger.error(e.getMessage());
				}
				logger.debug("File Check ...");

				if(saveFile.exists()){
					logger.debug("There is file");
					dbObjParams.put("B_BUILDID", B_BUILDID);
					HashMap<String, Object> resultMap = analysisRequestService.selectBID(dbObjParams);
					String B_ID = ObjectUtils.toString(resultMap.get("B_ID")).trim();
					String FL_FPATH = ObjectUtils.toString(saveFile).trim();
					//	-- 분석유형 (0:WEB, 1: Eclipse Plug-In, 2: Android Plug-In),6=cicd 7=vscode
					String FL_ANALYSISTYPE = "7";

					final HashMap<String, Object> params = new HashMap<String, Object>();
					params.put("U_ID", U_ID);
					params.put("B_ID", B_ID);
					params.put("B_BUILDID", B_BUILDID);
					params.put("B_BUILDTYPE", B_BUILDTYPE);
					params.put("FL_FPATH", FL_FPATH);
					params.put("FL_ANALYSISTYPE", FL_ANALYSISTYPE);
					params.put("PROJECT_ID", PROJECT_ID);

					//	00: 분석 요청 중, insertFPRListAnalysisRequest DB 입력
					HashMap<String, Object> result = analysisRequestService.insertFPRListAnalysisRequest(params);
					String FL_ID = ObjectUtils.toString(result.get("FL_ID")).trim();
					params.put("FL_ID", FL_ID);

					logger.debug("Before Run Process");

					RunProcessSCA runSCA = new RunProcessSCA();

					// 현재 Visual Studio 플러그인이 없으므로 값 고려없이 C프로그램명, C업무그룹명 값을 "99" (해당하지않는값) 로 처리
					runSCA.AnalysisSCA(B_BUILDTYPE, FL_FPATH, FL_ANALYSISTYPE, U_ID, B_ID, B_BUILDID, FL_ID, PROJECT_ID,"", "99", "99");

					logger.debug("After Run Process");

//						String SECUREBOARD_IP = null;
//						String SECUREBOARD_PORT = null;
//						try {
//							SECUREBOARD_IP = ObjectUtils.toString(InetAddress.getLocalHost().getHostAddress()).trim();
//							SECUREBOARD_PORT = ObjectUtils.toString(req.getServerPort()).trim();
//						} catch (UnknownHostException e) {
//							logger.error(e.getMessage());
//						}
					String URL = "http://"+ SECUREBOARD_MANAGEMENT_ADDRESS +":"+ SECUREBOARD_MANAGEMENT_PORT +"/SecureBoard/PlugIn/AnalysisResultsDetail/"+ FL_ID;

					jObj = new JSONObject();
					jObj.put("Status", "OK");
					jObj.put("URL", URL);
				}

			}
		} catch (Exception e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/RequestBuildIDXCode", method=RequestMethod.POST)
	public JSONObject RequestBuildIDXCode(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params){
		JSONObject jObj = new JSONObject();
		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			String encData = cipher.decryptString(ObjectUtils.toString(params.get("encData")).trim());
			if( !StringUtils.isEmpty(encData)){

				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);

				String radioBtnType = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("radioBtnType")).trim(), "UTF-8");
				logger.debug("Radio Btn Type : " + radioBtnType);
				//	빌드 아이디
				String B_BUILDID = null;
				//	빌드 제목
				String B_TITLE = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("fortifyTitle")).trim(), "UTF-8");
				logger.debug("Title : " + B_TITLE);
				//	빌드 타입(0:일반, 1:전수, 2:긴급)
				String B_BUILDTYPE = "0";
				//	U_ID
				String userID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userID")).trim(), "UTF-8");
				String U_ID = ObjectUtils.toString(plugInService.getUserU_ID(userID)).trim();
				logger.debug("userID : " + userID);

				String PROJECT_ID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("projectId")).trim(), "UTF-8");
				logger.debug("projectId : " + userID);

				//	플러그인
				//	Fortify ID 신규생성
				if(radioBtnType.equals("createFortifyID")){
					logger.debug("Create Mode");
					B_BUILDID = CommonUtils.getRandomString();

					HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
					dbObjParams.clear();
					dbObjParams.put("B_BUILDID", B_BUILDID);
					dbObjParams.put("B_TITLE", B_TITLE);
					dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
					dbObjParams.put("U_ID", U_ID);
					dbObjParams.put("PROJECT_ID", PROJECT_ID);
					analysisRequestService.insertBuildID(dbObjParams);

					jObj = new JSONObject();
					jObj.put("B_BUILDID", B_BUILDID);

				}


			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/RequestAnalysisFileUploadXCode", method=RequestMethod.POST)
	public JSONObject PlugInRequestAnalysisFileUploadXCode(MultipartHttpServletRequest req){
		JSONObject jObj = null;

		logger.debug("Success Call File Upload XCode Service");

		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");
			logger.debug("Before Parameter Parsing");
			String encData = cipher.decryptString(ObjectUtils.toString(req.getParameter("encData")).trim());
			logger.debug("After Parameter Parsing");
			if(StringUtils.isEmpty(encData)){ return null; }
			else {
				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);
				String radioBtnType = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("radioBtnType")).trim(), "UTF-8");
				logger.debug("Radio Btn Type : " + radioBtnType);
				//	빌드 아이디
				String B_BUILDID = null;
				//	빌드 제목
				String B_TITLE = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("fortifyTitle")).trim(), "UTF-8");
				logger.debug("Title : " + B_TITLE);
				//	빌드 타입(0:일반, 1:전수, 2:긴급)
				String B_BUILDTYPE = "0";
				//	U_ID
				String userID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userID")).trim(), "UTF-8");
				String U_ID = ObjectUtils.toString(plugInService.getUserU_ID(userID)).trim();
				logger.debug("userID : " + userID);

				String PROJECT_ID = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("projectId")).trim(), "UTF-8");
				logger.debug("projectId: " + PROJECT_ID);

				//	플러그인
				//	Fortify ID 신규생성
				if(radioBtnType.equals("createFortifyID")){
					logger.debug("Create Mode");
//					B_BUILDID = CommonUtils.getRandomString();
//
//					HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
//					dbObjParams.clear();
//					dbObjParams.put("B_BUILDID", B_BUILDID);
//					dbObjParams.put("B_TITLE", B_TITLE);
//					dbObjParams.put("B_BUILDTYPE", B_BUILDTYPE);
//					dbObjParams.put("U_ID", U_ID);
//					analysisRequestService.insertBuildID(dbObjParams);

					B_BUILDID = CommonUtils.filterXSS(URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("fortifyID")).trim(), "UTF-8"));
				}
				//	기존 Fortify ID 이용
				else if(radioBtnType.equals("selectFortifyID")){
					logger.debug("Modify Mode");
					B_BUILDID = CommonUtils.filterXSS(URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("fortifyID")).trim(), "UTF-8"));
				}

				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
				MultipartFile zipFile = req.getFile("zipFile");
				logger.debug("Before Get Filename");
				String zipFileName = CommonUtils.filterFilePath(zipFile.getOriginalFilename());
				logger.debug("After Get Filename");

				File New_WORKDIR = returnWorkPath(MANAGEMENT_PLUGINBASEDIR, B_BUILDID);
				logger.debug("Work Directory : " + New_WORKDIR);
				boolean resultMkdirs = New_WORKDIR.mkdirs();
				if(resultMkdirs){
					File saveFile = new File(New_WORKDIR, zipFileName);
					try {
						zipFile.transferTo(saveFile);
					} catch (IllegalStateException e) {
						logger.error(e.getMessage());
					} catch (IOException e) {
						logger.error(e.getMessage());
					}
					logger.debug("File Check ...");

					if(saveFile.exists()){
						logger.debug("There is file");
						dbObjParams.put("B_BUILDID", B_BUILDID);
						HashMap<String, Object> resultMap = analysisRequestService.selectBID(dbObjParams);
						String B_ID = ObjectUtils.toString(resultMap.get("B_ID")).trim();
						String FL_FPATH = ObjectUtils.toString(saveFile).trim();
						//	-- 분석유형 (0:WEB, 1: Eclipse Plug-In, 2: Android Plug-In , 3: C , 4 : XCode)
						String FL_ANALYSISTYPE = "4";

						final HashMap<String, Object> params = new HashMap<String, Object>();
						params.put("U_ID", U_ID);
						params.put("B_ID", B_ID);
						params.put("B_BUILDID", B_BUILDID);
						params.put("B_BUILDTYPE", B_BUILDTYPE);
						params.put("FL_FPATH", FL_FPATH);
						params.put("FL_ANALYSISTYPE", FL_ANALYSISTYPE);
						params.put("PROJECT_ID", PROJECT_ID);

						//	00: 분석 요청 중, insertFPRListAnalysisRequest DB 입력
						HashMap<String, Object> result = analysisRequestService.insertFPRListAnalysisRequest(params);
						String FL_ID = ObjectUtils.toString(result.get("FL_ID")).trim();
						params.put("FL_ID", FL_ID);

						logger.debug("Before Run Process");

						RunProcessSCA runSCA = new RunProcessSCA();
						runSCA.AnalysisSCAXCode(B_BUILDTYPE, FL_FPATH, FL_ANALYSISTYPE, U_ID, B_ID, B_BUILDID, FL_ID, PROJECT_ID);

						logger.debug("After Run Process");


						String URL = "http://"+ SECUREBOARD_MANAGEMENT_ADDRESS +":"+ SECUREBOARD_MANAGEMENT_PORT +"/SecureBoard/PlugIn/AnalysisResultsDetail/"+ FL_ID;

						jObj = new JSONObject();
						jObj.put("Status", "OK");
						jObj.put("URL", URL);
					}
				}
			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}

	@RequestMapping(value="/PlugIn/AnalysisResultsDetail/{FL_ID}")
	public String PlugInAnalysisResultsDetail(@PathVariable String FL_ID, Model model, @RequestParam HashMap<String, Object> params){
		model.addAttribute("FL_ID", FL_ID);
		model.addAttribute("B_BUILDTYPE", "0");

		int currentPageNo = 1;
		if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
			currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
		}

		//	분석결과 요약
		HashMap<String, Object> selectSummaryFprList = analysisResultsDetailService.selectSummaryFprList(FL_ID);
		model.addAttribute("selectSummaryFprList", selectSummaryFprList);

		//	분석결과 내역
		PaginationInfo paginationInfo = new PaginationInfo();
		paginationInfo.setCurrentPageNo(currentPageNo);
		paginationInfo.setRecordCountPerPage(10);
		paginationInfo.setPageSize(5);

		HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
		dbObjParams.clear();
		dbObjParams.put("FL_ID", FL_ID);
		dbObjParams.put("FD_SUPPRESS", "0");

		int totCnt = analysisResultsDetailService.selectFprDetailCnt(dbObjParams);
		paginationInfo.setTotalRecordCount(totCnt);
		int cntPerPage = paginationInfo.getRecordCountPerPage();
		int lastIndex = totCnt - (cntPerPage * (currentPageNo - 1));
		int firstIndex = lastIndex - cntPerPage + 1;
		if(firstIndex < 0){firstIndex = 1;}

		dbObjParams.put("firstIndex", ObjectUtils.toString(firstIndex).trim());
		dbObjParams.put("lastIndex", ObjectUtils.toString(lastIndex).trim());

		ArrayList<HashMap<String, Object>> selectFprDetail = analysisResultsDetailService.selectFprDetail(dbObjParams);

		model.addAttribute("paginationInfo", paginationInfo);
		model.addAttribute("selectFprDetail", selectFprDetail);
		//	\\분석결과 내역

		//	취약점 카운트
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

		model.addAttribute("CriticalCnt", CriticalCnt);
		model.addAttribute("HighCnt", HighCnt);
		model.addAttribute("MediumCnt", MediumCnt);
		model.addAttribute("LowCnt", LowCnt);

		return "plugin/PlugInAnalysisResultsDetail";
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/ProjectList", method=RequestMethod.POST)
	public JSONObject getProjectList(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		final String PlugIn_Version = "1.0.1";

		JSONObject jObj = null;
		try {
			ARIACipher cipher = new ARIACipher("fortify_secureboard");

			String encData = cipher.decryptString(ObjectUtils.toString(params.get("encData")).trim());
			if(!StringUtils.isEmpty(encData)){
				JSONObject encDataJObj = new ObjectMapper().readValue(encData, JSONObject.class);
				String userId = URLDecoder.decode(ObjectUtils.toString(encDataJObj.get("userId")).trim(), "UTF-8");
				int permission = plugInService.selectPermission(userId);
				JSONArray projectList = null;
				if(permission == 1) {
					projectList = plugInService.selectAllProjectList();
				} else {
					projectList = plugInService.selectProjectList(userId);
				}
				jObj = new JSONObject();
				jObj.put("projects", projectList);
			}
		} catch (InvalidKeyException e) {
			logger.error(e.getMessage());
		} catch (JsonParseException e) {
			logger.error(e.getMessage());
		} catch (JsonMappingException e) {
			logger.error(e.getMessage());
		} catch (IOException e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/PlugIn/ProjectListVSCode", method=RequestMethod.POST)
	public JSONObject getProjectListVSCode(HttpServletRequest req, @RequestParam HashMap<String, Object> params) {
		final String PlugIn_Version = "1.0.1";

		JSONObject jObj = null;
		try {

			String userId = ObjectUtils.toString(params.get("userId")).trim();

			if(!StringUtils.isEmpty(userId)){

				int permission = plugInService.selectPermission(userId);
				JSONArray projectList = null;
				if(permission == 1) {
					projectList = plugInService.selectAllProjectList();
				} else {
					projectList = plugInService.selectProjectList(userId);
				}
				jObj = new JSONObject();
				jObj.put("projects", projectList);
			}
		} catch (Exception e) {
			logger.error(e.getMessage());
		}

		return jObj;
	}
}
