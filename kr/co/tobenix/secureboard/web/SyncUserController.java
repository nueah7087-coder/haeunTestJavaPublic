package kr.co.tobenix.secureboard.web;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import egovframework.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import kr.co.tobenix.secureboard.core.analysis.AnalysisWorkQueue;
import kr.co.tobenix.secureboard.core.fortifySCA.RunProcessSCA;
import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.AccountService;
import kr.co.tobenix.secureboard.service.AnalysisRequestService;
import kr.co.tobenix.secureboard.service.AnalysisSuppressService;
import kr.co.tobenix.secureboard.service.SyncUserService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import kr.co.tobenix.secureboard.util.CompressionUtil;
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
import java.io.Console;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @Description	시큐어보드 > 인사정보동기화
 * @author 최진혁
 * @since 2021. 12.19
 */
@Controller
public class SyncUserController {
    private final static Logger logger = Logger.getLogger(SyncUserController.class);

    @Resource(name="syncUserService")
    private SyncUserService syncUserService;

    @RequestMapping(value="/SyncUserBatch", method = RequestMethod.GET)
    @ResponseBody
    public JSONObject syncUsetrBatch(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
    {
        syncUserService.syncUserBatchForGJBank();
        JSONObject jObj = new JSONObject();
        jObj.put("msg", "success");
        return jObj;

    }

    @RequestMapping(value="/projectSync", method = RequestMethod.GET)
    @ResponseBody
    public JSONObject projectSync(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model)
    {
        syncUserService.projectSync();
        JSONObject jObj = new JSONObject();
        jObj.put("msg", "success");
        return jObj;

    }


    @RequestMapping(value="/projectSyncUsingCurl", method = RequestMethod.GET)
    @ResponseBody
    public JSONObject projectSyncUsingCurl(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model) {
        syncUserService.projectSyncUsingCurl();
        JSONObject jObj = new JSONObject();
        jObj.put("msg", "success");
        return jObj;

    }

    /**
     * 시스템 리스트 샘플 데이터 반환
     */
    @ResponseBody
    @RequestMapping(value="/test/systemList", method = RequestMethod.POST)
    public String getSystemListSample() {
        return "["
                + "{\"cm_sysmsg\": \"시스템A\", \"cm_syscd\": \"123\"},"
                + "{\"cm_sysmsg\": \"시스템B\", \"cm_syscd\": \"456\"},"
                + "{\"cm_sysmsg\": \"시스템C\", \"cm_syscd\": \"789\"}"
                + "]";
    }

    /**
     * 특정 시스템 유저 리스트 샘플 데이터 반환
     */
    @ResponseBody
    @RequestMapping(value="/test/systemUserList", method = RequestMethod.POST)
    public String getSystemUserListSample(@RequestBody String sysCd) {
        if(sysCd.contains("123")){
            return "["
                    + "{\"cm_userid\": \"nslhu1\"},"
                    + "{\"cm_userid\": \"nslhu2\"},"
                    + "{\"cm_userid\": \"nslhu3\"}"
                    + "]";
        }else if(sysCd.contains("456")){
            return "["
                    + "{\"cm_userid\": \"nslhu4\"},"
                    + "{\"cm_userid\": \"nslhu5\"},"
                    + "{\"cm_userid\": \"nslhu6\"}"
                    + "]";
        }else if(sysCd.contains("789")){
            return "["
                    + "{\"cm_userid\": \"nslhu7\"},"
                    + "{\"cm_userid\": \"nslhu8\"},"
                    + "{\"cm_userid\": \"nslhu9\"}"
                    + "]";
        }else{
            return "["
                    + "{\"cm_sysmsg\": \"시스템A\", \"cm_syscd\": \"123\"},"
                    + "{\"cm_sysmsg\": \"시스템B\", \"cm_syscd\": \"456\"},"
                    + "{\"cm_sysmsg\": \"시스템C\", \"cm_syscd\": \"789\"}"
                    + "]";
        }
    }
}
