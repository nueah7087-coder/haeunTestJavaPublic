package kr.co.tobenix.secureboard.web;


import kr.co.tobenix.secureboard.service.ProjectSyncService;
import org.apache.log4j.Logger;
import org.json.simple.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;

@Controller
public class ProjectSyncController {

    private final static Logger logger = Logger.getLogger(ProjectSyncController.class);

    @Resource(name="projectSyncService")
    private ProjectSyncService projectSyncService;

    @RequestMapping(value="/ProjectSync")
    @ResponseBody
    public JSONObject ProjectSync(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
    {

        projectSyncService.projectSyncStart();

        JSONObject jObj = new JSONObject();
        jObj.put("msg", "success");
        return jObj;

    }
}
