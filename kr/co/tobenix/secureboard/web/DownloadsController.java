package kr.co.tobenix.secureboard.web;

import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.util.CommonUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.util.HashMap;

/**
 * @Description 시큐어보드 > 다운로드(관리자, 팀관리자, 사용자)
 * @author
 * @since 2019.10.24
 */
@Controller
public class DownloadsController {

	private final static Logger logger = Logger.getLogger(DownloadsController.class);

	/*
	@Resource(name = "projectManagementsService")
	private ProjectManagementsService projectManagementsService;
	 */
	private String guideFilename = PropVO.SECUREBOARD_GUIDE_FILENAME;
	private String user_guideFilename = PropVO.SECUREBOARD_USER_GUIDE_FILENAME;
	private String leader_guideFilename = PropVO.SECUREBOARD_LEADER_GUIDE_FILENAME;
	private String pluginFilename = PropVO.SECUREBOARD_PLUGIN_FILENAME;
	private String eclipseIdeFilename = PropVO.ECLIPSE_IDE_FILENAME;
	private String secu_guideFilename = PropVO.SECUREBOARD_SECU_GUIDE_FILENAME;

	@RequestMapping(value = "/Downloads")
	public String ProjectManagementSettings(HttpServletRequest req, @RequestParam HashMap<String, Object> params,
			Model model) {

		boolean isAuthorizedUser = CommonUtils.isAuthorizedUser(req);
		if (!isAuthorizedUser) {
			return "redirect:/j_spring_security_logout";
		}

		model.addAttribute("guideFilename", guideFilename);
		model.addAttribute("user_guideFilename", user_guideFilename);
		model.addAttribute("leader_guideFilename", leader_guideFilename);
		model.addAttribute("pluginFilename", pluginFilename);
		model.addAttribute("eclipseIdeFilename", eclipseIdeFilename);
		model.addAttribute("secu_guideFilename", secu_guideFilename);

		String page = CommonUtils.getPage(req, "Downloads");
		return page;
	}

	@RequestMapping(value = "/Downloads/{filename:.+}")
	public void PlugInAnalysisResultsDetail(@PathVariable String filename, HttpServletRequest req, HttpServletResponse res) {
		String path = req.getSession().getServletContext().getRealPath(String.format("WEB-INF/downloads/%s", filename));

		res.setContentType("application/octet-stream");
		res.setHeader("Content-Transfer-Encoding", "binary;");
		res.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");

		try {
			OutputStream os = res.getOutputStream();
			FileInputStream fis = new FileInputStream(path);
			int ncount = 0;
			byte[] bytes = new byte[1024];

			while ((ncount = fis.read(bytes)) != -1) {
				os.write(bytes, 0, ncount);
			}
			fis.close();
			os.close();
		} catch(FileNotFoundException e) {
			logger.error(e.getMessage());
		} catch(IOException e) {
			logger.error(e.getMessage());
		}
	}
}

