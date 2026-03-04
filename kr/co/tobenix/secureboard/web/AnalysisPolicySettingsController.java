package kr.co.tobenix.secureboard.web;

import java.util.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import kr.co.tobenix.secureboard.service.AnalysisPolicySettingsService;
import kr.co.tobenix.secureboard.service.mapper.AnalysisPolicySettingsMapper;
import kr.co.tobenix.secureboard.util.CommonUtils;

import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;


/**
 * @Description	시큐어보드 > 분석정책 설정(관리자)
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class AnalysisPolicySettingsController {
	
	private final static Logger logger = Logger.getLogger(AnalysisPolicySettingsController.class);

	@Resource(name="analysisPolicySettingsService")
	private AnalysisPolicySettingsService analysisPolicySettingsService;

	@Autowired
	private AnalysisPolicySettingsMapper analysisPolicySettingsMapper;
	
	@RequestMapping(value="/AnalysisPolicySettings")
	public String AnalysisPolicySettings(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> params
			, Model model){
		
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }
		
		ArrayList<HashMap<String, Object>> projectList = analysisPolicySettingsService.selectProjectList();
		model.addAttribute("projectList", projectList);
		
		String searchProjectId = ObjectUtils.toString(params.get("searchProjectId")).trim();
		if(searchProjectId.equals("") && projectList.size() > 0) {
			searchProjectId = ObjectUtils.toString(projectList.get(0).get("PROJECT_ID")).trim();
		}
		model.addAttribute("searchProjectId", searchProjectId);

		String FilterProjectId = ObjectUtils.toString(params.get("FilterProjectId")).trim();

		if( "-".equals(FilterProjectId))
		{
			FilterProjectId = "";
		}

		logger.debug("searchProjectId : " + searchProjectId);
		logger.debug("FilterProjectId : " + FilterProjectId);

		model.addAttribute("FilterProjectId", FilterProjectId);

		if(FilterProjectId.equals(""))
		{
			ArrayList<String> showCategoryList = analysisPolicySettingsService.showCategoryList(searchProjectId);
			model.addAttribute("showCategoryList", showCategoryList);
		}
		else
		{
			ArrayList<String> showCategoryList = analysisPolicySettingsService.showCategoryFilterList(FilterProjectId);
			model.addAttribute("showCategoryList", showCategoryList);
		}



		ArrayList<HashMap<String, String>> showPolicyCategoryList = analysisPolicySettingsService.showPolicyCategoryList(searchProjectId);
		model.addAttribute("showPolicyCategoryList", showPolicyCategoryList);

		String page = CommonUtils.getPage(req, "AnalysisPolicySettings");
		return page;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/CategoryPlus")
	public JSONObject CategoryPlus(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}		
		
		String Category = ObjectUtils.toString(params.get("Category")).trim();
		if(StringUtils.isEmpty(Category)){ return null; }
		else {
			analysisPolicySettingsService.insertPolicyCategory(Category);
		}
		
		JSONObject jObj = new JSONObject();
		return jObj;
	}
	
	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/CategoryMinus")
	public JSONObject CategoryMinus(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}
		
		String Category = ObjectUtils.toString(params.get("Category")).trim();
		if(StringUtils.isEmpty(Category)){ return null; }
		else {
			analysisPolicySettingsService.deletePolicyCategory(Category);
		}
		
		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/save", method= RequestMethod.POST)
	public JSONObject save(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}
		
		String projectId = (String) param.get("projectId");
		List<Map<String, String>> policyList = (List<Map<String, String>>) param.get("policyList");
		
		analysisPolicySettingsService.deletePolicyByProjectId(projectId);

		boolean policyListIsEmpty = ObjectUtils.toString(policyList.get(0).get("id")).trim().isEmpty();

		if(policyListIsEmpty == false) {
			analysisPolicySettingsService.insertPolicy(param);
		}

		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/getCategoryList", method=RequestMethod.POST)
	public JSONObject getCategoryList(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String TEMP_ID = ObjectUtils.toString(params.get("TEMP_ID")).trim();

		if( TEMP_ID.length() == 0)
		{
			TEMP_ID = null;
		}

		ArrayList<String> categoryList = analysisPolicySettingsMapper.OrgTempCategoryList(params);

		JSONObject jObj = new JSONObject();

		jObj.put("result", categoryList);
		jObj.put("status", "ok");

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/saveTemplate", method= RequestMethod.POST)
	public JSONObject saveTemplate(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		String TEMP_NAME = (String) param.get("TEMP_NAME");
		List<Map<String, String>> policyList = (List<Map<String, String>>) param.get("policyList");

		logger.info("TEMP_NAME : " + TEMP_NAME);
		logger.info("policyList : " + policyList);


		HashMap<String, String> dbObjParams = new HashMap<String, String>();
		dbObjParams.put("TempName", TEMP_NAME);
		dbObjParams.put("U_ID", UID);

		analysisPolicySettingsMapper.insertTemp(dbObjParams);

		String TEMP_ID = analysisPolicySettingsMapper.selectTempMax();


		param.put("TEMP_ID",TEMP_ID);


		analysisPolicySettingsMapper.insertTempCategory(param);


		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/getTemplateList", method=RequestMethod.POST)
	public JSONObject getTemplateList(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}


		List<HashMap<String, String>> templateList = analysisPolicySettingsMapper.TempList();

		JSONObject jObj = new JSONObject();

		jObj.put("result", templateList);
		jObj.put("status", "ok");

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/getTempPolicyList", method=RequestMethod.POST)
	public JSONObject getTempPolicyList(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String TEMP_ID = ObjectUtils.toString(params.get("TEMP_ID")).trim();

		ArrayList<String> categoryList = analysisPolicySettingsMapper.TempCategoryList(TEMP_ID);

		JSONObject jObj = new JSONObject();

		jObj.put("result", categoryList);
		jObj.put("status", "ok");

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/deleteTemplate", method=RequestMethod.POST)
	public JSONObject deleteTemplate(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String TEMP_ID = ObjectUtils.toString(params.get("TEMP_ID")).trim();

		analysisPolicySettingsMapper.deleteTempCategory(TEMP_ID);

		analysisPolicySettingsMapper.deleteTemp(TEMP_ID);

		JSONObject jObj = new JSONObject();

		jObj.put("status", "ok");

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/getTempInfo", method=RequestMethod.POST)
	public JSONObject getTempInfo(
			HttpServletRequest req
			, @RequestParam HashMap<String, String> params){

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		String TEMP_ID = ObjectUtils.toString(params.get("TEMP_ID")).trim();

		HashMap<String, String> tempList = null;
		ArrayList<String> categoryList = null;
		ArrayList<String> policyList = null;

		try
		{

			tempList = analysisPolicySettingsMapper.selectTemp(TEMP_ID);

			categoryList = analysisPolicySettingsMapper.OrgTempCategoryList(params);

			policyList = analysisPolicySettingsMapper.TempCategoryList(TEMP_ID);

		}catch (Exception ex)
		{
			logger.error(ex.toString());
		}



		JSONObject jObj = new JSONObject();

		jObj.put("TEMP_NAME", tempList.get("TEMP_NAME"));
		jObj.put("category", categoryList);
		jObj.put("policy", policyList);
		jObj.put("status", "ok");

		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/AnalysisPolicySettings/updateTemplate", method= RequestMethod.POST)
	public JSONObject updateTemplate(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if(isAuthorizedUser == false){ return null;}

		HttpSession session = req.getSession();
		String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();

		String TEMP_ID = (String) param.get("TEMP_ID");
		String TEMP_NAME = (String) param.get("TEMP_NAME");
		List<Map<String, String>> policyList = (List<Map<String, String>>) param.get("policyList");


		HashMap<String, String> dbObjParams = new HashMap<String, String>();
		dbObjParams.put("TEMP_ID", TEMP_ID);
		dbObjParams.put("TEMP_NAME", TEMP_NAME);


		try
		{
			analysisPolicySettingsMapper.updateTemp(dbObjParams);

			analysisPolicySettingsMapper.deleteTempCategory(TEMP_ID);

			analysisPolicySettingsMapper.insertTempCategory(param);
		}catch (Exception ex)
		{
			logger.error(ex.toString());
		}


		JSONObject jObj = new JSONObject();
		return jObj;
	}
	
}
