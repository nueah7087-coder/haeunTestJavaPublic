package kr.co.tobenix.secureboard.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import kr.co.tobenix.secureboard.service.ProjectSettingsService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * @Description	시큐어보드 > 프로젝트 설정(관리자)
 * @author 임상선
 * @since 2018. 01.10
 */
@Controller
public class ProjectSettingsController {
	
	private final static Logger logger = Logger.getLogger(ProjectSettingsController.class);

	@Resource(name="projectSettingsService")
	private ProjectSettingsService projectSettingsService;
	
	@RequestMapping(value="/ProjectSettings")
	public String AnalysisPolicySettings(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){
		
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return "redirect:/j_spring_security_logout";
		}

		List<Map<String, Object>> projectList = projectSettingsService.selectProjectList(new HashMap<String, Object>());
		model.addAttribute("projectList", projectList);
		
		String page = CommonUtils.getPage(req, "ProjectSettings");
		return page;
	}

	@ResponseBody
	@RequestMapping(value="/ProjectSettings/addProject", method= RequestMethod.POST)
	public JSONObject addProject(HttpServletRequest req, @RequestBody Map<String, String> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		projectSettingsService.insertProject(param);

		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/ProjectSettings/updateProject", method= RequestMethod.POST)
	public JSONObject updateProject(HttpServletRequest req, @RequestBody Map<String, Object> param) {
		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return null;
		}

		String batchTerm = ObjectUtils.toString(param.get("batchTerm")).trim();
		String batchBeginDate = ObjectUtils.toString(param.get("batchBeginDate")).trim();
		String batchTime = ObjectUtils.toString(param.get("batchTime")).trim();

		String compareDate = batchBeginDate + batchTime;

		String nowDate = CommonUtils.getNowDate();

		String nextDate = "";

		int intCompare = CommonUtils.getCompareDate(nowDate , compareDate);

		// 시작일시가 현재 일시 보다 큰 경우
        // 시작일을 다음 실행일로 정의
		if( intCompare < 0 )
		{
			nextDate = batchBeginDate;
		}
		else
		{
		    // 시작일시가 현재 일시 보다 작은 경우
            // 시작일을 기준으로 다음 일자를 계산 한다.
			nextDate = nowDate.substring(0,8);

			// 일 기준
            if( "10".equals(batchTerm))
            {
                nextDate = CommonUtils.addDay(nextDate , batchTime);
            }
            // 주 기준
            else if( "20".equals(batchTerm))
            {
                nextDate = CommonUtils.addWeek(batchBeginDate , nextDate);
            }
            // 월 기준
            else if( "30".equals(batchTerm))
            {
                nextDate = CommonUtils.addModth(batchBeginDate , nextDate);
            }
            // 년 기준
            else if( "40".equals(batchTerm))
            {
                nextDate = CommonUtils.addYear(batchBeginDate , nextDate);
            }
		}

		logger.debug("batchTerm : " + batchTerm);
		logger.debug("batchBeginDate : " + batchBeginDate);
		logger.debug("batchTime : " + batchTime);
		logger.debug("nowDate : " + nowDate);
		logger.debug("intCompare : " + intCompare);
		logger.debug("nextDate : " + nextDate);


		param.put("nextDate" , nextDate);

		logger.debug("param : " + param);

		try {

			projectSettingsService.updateProject(param);
		}
		catch (Exception ex)
		{
			logger.error(ex.getMessage());
		}

		JSONObject jObj = new JSONObject();
		return jObj;
	}

	@ResponseBody
	@RequestMapping(value="/ProjectSettings/GetBatchList", method=RequestMethod.POST)
	public JSONObject GetBatchList(
			HttpServletRequest req
			, @RequestParam HashMap<String, Object> param){


		JSONObject jObj = new JSONObject();

		JSONArray resultList = projectSettingsService.selectBatchList(param);

		String result = resultList.toJSONString();

		jObj.put("resultList", result);

		// UPDATE BATCH_NEXT_DATE
		try {

			ArrayList<HashMap<String, Object>> dataList = new ObjectMapper().readValue(result, ArrayList.class);

			for(HashMap<String, Object> hashMap : dataList){

				String PROJECT_ID = ObjectUtils.toString(hashMap.get("PROJECT_ID")).trim();
				String BATCH_TERM = ObjectUtils.toString(hashMap.get("BATCH_TERM")).trim();
				String BATCH_NEXT_DATE = ObjectUtils.toString(hashMap.get("BATCH_NEXT_DATE")).trim();

				HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

				dbObjParams.put("projectId", PROJECT_ID);
				dbObjParams.put("nextDate", BATCH_NEXT_DATE);
				dbObjParams.put("BATCH_TERM", BATCH_TERM);


				projectSettingsService.updateNextDate(dbObjParams);

			}
		}
		catch (Exception ex)
		{
			logger.error("UPDATE BATCH_NEXT_DATE : " + ex.getMessage());
		}


		return jObj;
	}

}
