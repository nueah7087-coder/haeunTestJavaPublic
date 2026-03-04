package kr.co.tobenix.secureboard.web;

import kr.co.tobenix.secureboard.service.GenInspectResultService;
import kr.co.tobenix.secureboard.service.ProjectResultsService;
import kr.co.tobenix.secureboard.util.CommonUtils;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.json.simple.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class GenInspectResultController {

    private final static Logger logger = Logger.getLogger(ProjectResultsController.class);

    @Resource(name="GenInspectResultService")
    private GenInspectResultService genInspectResultService;

    
    //기본페이지
    @RequestMapping(value="/GenInspectResult")
    public String genInspectResult(HttpServletRequest req, Model model){

        //0.로그인 검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){
            return "redirect:/j_spring_security_logout";
        }

        //1.U_ID & userLevel 체크
        HttpSession session = req.getSession();
        String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
        String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

        //2.userLevel = 2 일경우 (책임자일경우) DB전달객체에 U_ID추가
        HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
        switch (userLevel) {
            case "2": dbObjParams.put("U_ID", UID);
                break;
        }

        //3.프로젝트리스트 가져오기
        try {
            List<Map<String, Object>> projectList = genInspectResultService.selectProjectList(dbObjParams);
            model.addAttribute("projectList", projectList);

        } catch (Exception ex) {
            logger.error(ex.getMessage());
        }

        //4.페이지 리턴
        String page = CommonUtils.getPage(req, "GenInspectResult");
        return page;
    }
    
    
    //분석리스트
    @RequestMapping(value="/ProjectGenResultsList")
    public String AnalysisResultsList(HttpServletRequest req, @RequestParam HashMap<String, Object> params, Model model){

        //0.로그인검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){ return "redirect:/j_spring_security_logout"; }

        //1.Project_ID DB전달객체 및 model에 추가
        HashMap<String, Object> dbObjParams = new HashMap<String, Object>();

        String PROJECT_ID = ObjectUtils.toString(params.get("PROJECT_ID")).trim();
        if(StringUtils.isEmpty(PROJECT_ID)){ return "PROJECT_ID"; }
        model.addAttribute("PROJECT_ID", PROJECT_ID);
        dbObjParams.put("PROJECT_ID", PROJECT_ID);

        //2.PageIndex (현재 사용x 구버전UIUX에서는 사용)
        int currentPageNo = 1;
        if( !StringUtils.isEmpty(ObjectUtils.toString(params.get("pageIndex")).trim())){
            currentPageNo = Integer.parseInt(ObjectUtils.toString(params.get("pageIndex")).trim());
        }

        //3.U_ID
        HttpSession session = req.getSession();
        String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
        String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

        //4.책임자일경우 DB전달객체에 U_ID추가
        switch (userLevel) {
            case "2": dbObjParams.put("U_ID", UID);
                break;
        }

        //5.분석결과 가져오기
        try {
            List<Map<String, Object>> fprList = genInspectResultService.selectFprList(dbObjParams);
            for(Map<String, Object> fprListMap : fprList){
                fprListMap.put("FL_STATUS", ObjectUtils.toString(fprListMap.get("FL_STATUS")).trim());
            }

//			model.addAttribute("paginationInfo", paginationInfo);
            model.addAttribute("fprList", fprList);

        }
        catch (Exception ex)
        {
            logger.error(ex.getMessage());
        }

        return "plugin/ProjectResultsList";
    }

    @RequestMapping(value="/GenInspectResults/XlsxDownload")
    public void genInspectResultXlsxDownload(HttpServletRequest req, HttpServletResponse res,String projectId) throws IOException {

        // 로그인검증
        boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
        if(isAuthorizedUser == false){ return; }

        // U_ID & userLevel 체크
        HttpSession session = req.getSession();
        String UID = ObjectUtils.toString(session.getAttribute("UID")).trim();
        String userLevel = ObjectUtils.toString(session.getAttribute("userLevel")).trim();

        // userLevel = 2 일경우 (책임자일경우) DB전달객체에 U_ID추가
        HashMap<String, Object> dbObjParams = new HashMap<String, Object>();
        switch (userLevel) {
            case "2": dbObjParams.put("U_ID", UID);
                break;
        }

        // 결과객체 생성
        List<Map<String, Object>> projectList = new ArrayList<>();

        // 프로젝트리스트 가져오기
        try {
            projectList = genInspectResultService.selectProjectList(dbObjParams);

        } catch (Exception ex) {
            logger.error(ex.getMessage());
        }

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
        row.createCell(1).setCellValue("프로젝트 기간");
        row.createCell(2).setCellValue("남은 기간");
        row.createCell(3).setCellValue("분석요청 건수");
        row.createCell(4).setCellValue("Critical");
        row.createCell(5).setCellValue("High");
        row.createCell(6).setCellValue("Total");
        row.createCell(7).setCellValue("파일 수");
        row.createCell(8).setCellValue("LOC");

        // 내용 생성(출력 본문)
        for (int i = 0 ; i < projectList.size() ; i++) {

            String PROJECT_NAME = ObjectUtils.toString(projectList.get(i).get("PROJECT_NAME")).trim();
            String PROJECT_DATE = ObjectUtils.toString(projectList.get(i).get("PROJECT_BEGIN_DATE")).trim() + " ~ " +  ObjectUtils.toString(projectList.get(i).get("PROJECT_END_DATE")).trim();
            String PROJECT_TERM = ObjectUtils.toString(projectList.get(i).get("PROJECT_TERM")).trim();
            String PROJECT_REQUESTCNT = ObjectUtils.toString(projectList.get(i).get("REQUESTCNT")).trim();
            String CRITICAL_COUNT = ObjectUtils.toString(projectList.get(i).get("CRITICAL_COUNT")).trim();
            String HIGH_COUNT = ObjectUtils.toString(projectList.get(i).get("HIGH_COUNT")).trim();
            String SUM_COUNT = ObjectUtils.toString(projectList.get(i).get("SUM_COUNT")).trim();
            String J_FL_NFILE = ObjectUtils.toString(projectList.get(i).get("FL_NFILE")).trim();
            String J_FL_LOC = ObjectUtils.toString(projectList.get(i).get("FL_LOC")).trim();

            row = sheet.createRow(rowNum++);

            row.createCell(0).setCellValue(PROJECT_NAME);
            row.createCell(1).setCellValue(PROJECT_DATE);
            row.createCell(2).setCellValue(PROJECT_TERM);
            row.createCell(3).setCellValue(PROJECT_REQUESTCNT);
            row.createCell(4).setCellValue(CRITICAL_COUNT);
            row.createCell(5).setCellValue(HIGH_COUNT);
            row.createCell(6).setCellValue(SUM_COUNT);
            row.createCell(7).setCellValue(J_FL_NFILE);
            row.createCell(8).setCellValue(J_FL_LOC);

        }

        sheet.setColumnWidth(0,10000 );
        sheet.setColumnWidth(1,10000 );
        sheet.setColumnWidth(2,4000 );
        sheet.setColumnWidth(3,4000 );
        sheet.setColumnWidth(4,4000 );
        sheet.setColumnWidth(5,4000 );
        sheet.setColumnWidth(6,4000 );
        sheet.setColumnWidth(7,4000 );
        sheet.setColumnWidth(8,4000 );

        // PROJECT_ID가 있을경우, 새로운 시트 생성
        if(!projectId.isEmpty()){
            // DB접근 객체 초기화
            dbObjParams.clear();
            dbObjParams.put("PROJECT_ID", projectId);

            // fprlist 정보조회
            List<Map<String, Object>> fprList = genInspectResultService.selectFprList(dbObjParams);
            for(Map<String, Object> fprListMap : fprList){
                fprListMap.put("FL_STATUS", ObjectUtils.toString(fprListMap.get("FL_STATUS")).trim());
            }

            // 시트생성
            SXSSFSheet fprsheet = (SXSSFSheet) workbook.createSheet("분석 결과");
            fprsheet.setRandomAccessWindowSize(SXSSFWorkbook.DEFAULT_WINDOW_SIZE);

            // 출력 row생성
            int fprsheetRownum = 1;
            row = fprsheet.createRow(fprsheetRownum++);

            // 출력 cell 생성
            row.createCell(1).setCellValue("순번");
            row.createCell(2).setCellValue("상태");
            row.createCell(3).setCellValue("요청타입");
            row.createCell(4).setCellValue("분석타입");
            row.createCell(5).setCellValue("분석제목");
            row.createCell(6).setCellValue("이름");
            row.createCell(7).setCellValue("부서");
            row.createCell(8).setCellValue("프로젝트명");
            row.createCell(9).setCellValue("분석날짜");
            row.createCell(10).setCellValue("분석시간");
            row.createCell(11).setCellValue("C");
            row.createCell(12).setCellValue("H");
            row.createCell(13).setCellValue("파일 수");
            row.createCell(14).setCellValue("LOC");

            // 내용 생성(출력 본문)
            for (int i = 0 ; i < fprList.size() ; i++) {
                String rownum = ObjectUtils.toString(fprList.get(i).get("ROWNUM")).trim();
                String status = ObjectUtils.toString(fprList.get(i).get("FL_STATUS")).trim();
                if (status.equals("00")) {
                    status = "분석가능여부 확인 중";
                } else if (status.equals("21")) {
                    status = "압축파일 에러";
                } else if (status.equals("22")) {
                    status = "분석가능 소스파일 없음";
                } else if (status.equals("23")) {
                    status = "소스파일 HashCode 다름";
                } else if (status.equals("30")) {
                    status = "빌드요청";
                } else if (status.equals("32")) {
                    status = "빌드 중";
                } else if (status.equals("41")) {
                    status = "소스파일 컴파일 실패";
                } else if (status.equals("50")) {
                    status = "분석요청";
                } else if (status.equals("52")) {
                    status = "분석 중";
                } else if (status.equals("60")) {
                    status = "분석결과 변환 중";
                } else if (status.equals("61")) {
                    status = "분석 완료";
                } else if (status.equals("70")) {
                    status = "분석 실패";
                } else if (status.equals("71")) {
                    status = "분석결과 변환 실패";
                } else {
                    status = "알수 없는 상태값";
                }

                String analysistype = ObjectUtils.toString(fprList.get(i).get("FL_ANALYSISTYPE")).trim();
                if(analysistype.equals("0")){
                    analysistype = "WEB";
                }else if(analysistype.equals("1")){
                    analysistype = "Eclipse";
                }else if(analysistype.equals("2")){
                    analysistype = "Android";
                }else if(analysistype.equals("3")){
                    analysistype = "C";
                }else if(analysistype.equals("4")){
                    analysistype = "XCode";
                }else if(analysistype.equals("5")){
                    analysistype = "BATCH";
                }else if(analysistype.equals("6")){
                    analysistype = "git";
                }
                String buildtype = ObjectUtils.toString(fprList.get(i).get("BUILDTYPE")).trim();
                if(buildtype.equals("0")){
                    buildtype="일반";
                }else if(buildtype.equals("1")){
                    buildtype="전수";
                }
                String title = ObjectUtils.toString(fprList.get(i).get("TITLE")).trim();
                String name = ObjectUtils.toString(fprList.get(i).get("NAME")).trim();
                String team = ObjectUtils.toString(fprList.get(i).get("TEAM")).trim();
                String projectName = ObjectUtils.toString(fprList.get(i).get("PROJECT_NAME")).trim();
                String stime = ObjectUtils.toString(fprList.get(i).get("FL_STIME")).trim();
                String laptime = ObjectUtils.toString(fprList.get(i).get("FL_LAPTIME")).trim();
                String criticalcnt = ObjectUtils.toString(fprList.get(i).get("FL_CRITICALCNT")).trim();
                String highcnt = ObjectUtils.toString(fprList.get(i).get("FL_HIGHCNT")).trim();
                String nfile = ObjectUtils.toString(fprList.get(i).get("FL_NFILE")).trim();
                String loc = ObjectUtils.toString(fprList.get(i).get("FL_LOC")).trim();

                row = fprsheet.createRow(fprsheetRownum++);

                row.createCell(1).setCellValue(rownum);
                row.createCell(2).setCellValue(status);
                row.createCell(3).setCellValue(analysistype);
                row.createCell(4).setCellValue(buildtype);
                row.createCell(5).setCellValue(title);
                row.createCell(6).setCellValue(name);
                row.createCell(7).setCellValue(team);
                row.createCell(8).setCellValue(projectName);
                row.createCell(9).setCellValue(stime);
                row.createCell(10).setCellValue(laptime);
                row.createCell(11).setCellValue(criticalcnt);
                row.createCell(12).setCellValue(highcnt);
                row.createCell(13).setCellValue(nfile);
                row.createCell(14).setCellValue(loc);

            }

            fprsheet.setColumnWidth(1,4000 );
            fprsheet.setColumnWidth(2,4000 );
            fprsheet.setColumnWidth(3,4000 );
            fprsheet.setColumnWidth(4,4000 );
            fprsheet.setColumnWidth(5,7000 );
            fprsheet.setColumnWidth(6,7000 );
            fprsheet.setColumnWidth(7,10000 );
            fprsheet.setColumnWidth(8,10000 );
            fprsheet.setColumnWidth(9,7000 );
            fprsheet.setColumnWidth(10,6000 );
            fprsheet.setColumnWidth(11,4000 );
            fprsheet.setColumnWidth(12,4000 );
            fprsheet.setColumnWidth(13,4000 );
            fprsheet.setColumnWidth(14,4000 );
        }

        // 파일생성 (컨텐츠 타입과 파일명 지정)
        res.setContentType("ms-vnd/excel");
        res.setHeader("Content-Disposition","attachment;filename=GenInspectResultList.xlsx");

        // 파일생성 (엑셀 파일 생성)
        workbook.write(res.getOutputStream());
        workbook.close();

    }


    @ResponseBody
    @RequestMapping(value="/GenInspectResults/searchProjectList",method = RequestMethod.POST)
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
            totCnt = genInspectResultService.selectMyProjectListCnt(dbObjParams);
            projectList = genInspectResultService.selectMyProjectList(dbObjParams);
        } else if ("2".equals(userLevel)) {
            totCnt = genInspectResultService.selectLeaderProjectListCnt(dbObjParams);
            projectList = genInspectResultService.selectLeaderProjectList(dbObjParams);
        } else if ("1".equals(userLevel)) {
            totCnt = genInspectResultService.selectAllProjectListCnt(dbObjParams);
            projectList = genInspectResultService.selectAllProjectList(dbObjParams);
        }

        jObj.put("draw",draw);
        jObj.put("recordsTotal", totCnt);
        jObj.put("recordsFiltered", totCnt);
        jObj.put("data",projectList);

        return jObj;

    }
}
