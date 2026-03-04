package kr.co.tobenix.secureboard.web;

import kr.co.tobenix.secureboard.properties.PropVO;
import kr.co.tobenix.secureboard.service.AccountService;
import org.apache.commons.httpclient.*;
import org.apache.commons.httpclient.methods.GetMethod;
import org.apache.commons.httpclient.methods.PostMethod;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.util.HashMap;

import static org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;

@Controller
public class SsoController {
    public static final String SSO_API_VERSION = "/v1";
    public static final String SSO_API = "/api" + SSO_API_VERSION + "/sso";
    public static final String CHECK_SERVER_URL = SSO_API + "/checkserver";
    public static final String TOKEN_AUTHORIZATION_URL = "/sso/validateTicket";

    @Autowired
    private AccountService accountService;

    @Autowired
    AuthenticationManager authenticationManager;



    @RequestMapping(value = "/sso/business")
    public String ssoIndex(Model model) throws UnsupportedEncodingException, IOException {
        System.out.println("[[[ ssobusiness ]]]");

        HttpClient httpClient = new HttpClient();
        System.out.println("[[[ HttpClient create ]]]");
        GetMethod httpget = new GetMethod(PropVO.SSO_AUTH_URL+(CHECK_SERVER_URL));
        System.out.println("[[[ httpget create ]]] : "+httpget);
        httpClient.setConnectionTimeout(Integer.parseInt(PropVO.SSO_CONNECTION_TIMEOUT));
        System.out.println("[[[ setConnectionTimeout ]]]");
        httpClient.setTimeout(Integer.parseInt(PropVO.SSO_CONNECTION_TIMEOUT));
        System.out.println("[[[ setTimeout ]]]");
        String postResponse="";
        try {
            int statusCode = httpClient.executeMethod(httpget);
            System.out.println("[[[ statusCode ]]] : "+statusCode);

            postResponse = httpget.getResponseBodyAsString();
            System.out.println("[[[ postResponse ]]] : "+postResponse);

            if(statusCode == HttpStatus.SC_OK) {
                System.out.println("Success!");
            } else {
                System.out.println("Fail! statusCode : " + statusCode);
            }
        }  catch (HttpException httpException) {
            // SSO 인증서버와 통신이 되지 않을 경우 ID/PW 페이지로 리다이렉션
            System.out.println("[Bussiness Exception Of Network] : " + httpException.toString());
            return PropVO.SSO_IDPW_LOGIN_PAGE;
        }
        BufferedReader rd = new BufferedReader(new InputStreamReader(httpget.getResponseBodyAsStream(), "UTF-8"));
        try {
            String httpResponse = "";
            httpResponse = rd.readLine();
            System.out.println("[httpResponse] : " + httpResponse);
            JSONParser parser = new JSONParser();
            Object object = parser.parse(httpResponse);
            JSONObject jsonObject = (JSONObject)object;
            String resultCode = (String)jsonObject.get("resultCode");
            System.out.println("[resultCode] : " + resultCode);
            if(resultCode == null || resultCode.equals(PropVO.SSO_RESULT_CODE_SUCCESS)==false) {
                throw new Exception("resultCode : " + resultCode);
            }
        } catch (Exception e) {
            // TODO: handle exception
            System.out.println("[Bussiness Exception] : " + e.toString());
            model.addAttribute("error", e.toString());
            return PropVO.SSO_ERROR_PAGE;
        } finally {
            rd.close();
        }

        model.addAttribute("agentId", PropVO.SSO_AGENT_ID);
        model.addAttribute("sendUrl", PropVO.SSO_AUTH_URL);
        return "business";
    }

//    @RequestMapping(value = "/checkauth2")
//    public String ssoCheckauth(Model model, HttpServletRequest request) {
//        System.out.println("[[[ ssoCheckauth ]]]");
//
//        String resultCode = request.getParameter("resultCode") == null ? "" : request.getParameter("resultCode");
//        String secureToken = request.getParameter("secureToken") == null ? "" : request.getParameter("secureToken");
//        String secureSessionId = request.getParameter("secureSessionId") == null ? "" : request.getParameter("secureSessionId");
//        String clientIp = request.getParameter("clientIp") == null ? "" : request.getParameter("clientIp");
//
//        String resultMessage = "";
//        String returnUrl = "";
//
//        if(resultCode.equals(PropVO.SSO_RESULT_CODE_SUCCESS) && "".equals(secureToken) == false && "".equals(resultCode) == false) {
//            HttpClient httpClient = new HttpClient();
//            PostMethod httpPost = new PostMethod();
//            httpClient.setConnectionTimeout(Integer.parseInt(PropVO.SSO_CONNECTION_TIMEOUT));
//            httpClient.setTimeout(Integer.parseInt(PropVO.SSO_CONNECTION_TIMEOUT));
//            try {
//                //인증서버에 토큰 검증 및 사용자 정보를 요청하기 위해 httpclient를 사용하여 전달
//                httpPost = new PostMethod(PropVO.SSO_AUTH_URL+TOKEN_AUTHORIZATION_URL);
//
//                NameValuePair[] params = {
//                        new NameValuePair("secureToken", secureToken),
//                        new NameValuePair("secureSessionId", secureSessionId),
//                        new NameValuePair("requestData", PropVO.SSO_REQUEST_DATA),
//                        new NameValuePair("agentId", PropVO.SSO_AGENT_ID),
//                        new NameValuePair("clientIp", clientIp)
//                };
//                System.out.println("params : "+params);
//                httpPost.setQueryString(params);
//                int statusCode = httpClient.executeMethod(httpPost);
//
//                if(statusCode == HttpStatus.SC_OK) {
//                    System.out.println("Success!");
//                } else {
//                    System.out.println("Fail! statusCode : " + statusCode);
//                }
//
//                String httpResponse = "";
//                BufferedReader rd = new BufferedReader(new InputStreamReader(httpPost.getResponseBodyAsStream(), "UTF-8"));
//                try {
//                    httpResponse = rd.readLine();
//                } catch (IllegalArgumentException e) {
//                    System.out.println("failed to Response buffer reader");
//                } catch (IOException e) {
//                    System.out.println("failed to Response buffer reader");
//                } finally {
//                    rd.close();
//                }
//
//                System.out.println("[httpResponse] : " + httpResponse);
//                JSONParser jsonParser = new JSONParser();
//                JSONObject jsonObject = (JSONObject) jsonParser.parse(httpResponse);
//
//                //사용자 요청 정보
//                JSONObject dataObject = (JSONObject) jsonObject.get("user");
//                //결과 코드와 메세지
//                resultCode = (String) jsonObject.get("resultCode");
//                resultMessage = (String) jsonObject.get("resultMessage");
//                //Return URL(인증서버에서 리다이렉션될 주소를 전달)
//                returnUrl = (String) jsonObject.get("returnUrl");
//
//                HttpSession httpSession = request.getSession();
//                //요청 데이터 정보 추출
//                if(PropVO.SSO_RESULT_CODE_SUCCESS.equals(resultCode)) {
//                    //검증 성공
//                    String[] keys = PropVO.SSO_REQUEST_DATA.split(",");
//
//                    for(int i=0; i<keys.length; i++) {
//                        String value = (String) dataObject.get(keys[i]);
//                        if(value == null) {
//                            continue;
//                        }
//                        httpSession.setAttribute(keys[i], value);
//                    }
//                } else {
//                    // SSO 검증 실패 (로그아웃 필요)
//                    return PropVO.SSO_ERROR_PAGE;
//                }
//
//                //결과 코드와 메세지, 사용자 요청 데이터를 세션에 저장
//                httpSession.setAttribute("resultCode", resultCode);
//                httpSession.setAttribute("resultMessage", resultMessage);
//            } catch (Exception e) {
//                System.out.println("[checkauth Exception] : " + e.toString());
//                return PropVO.SSO_ERROR_PAGE;
//            } finally {
//                httpPost.releaseConnection();
//            }
//        } else {
//            System.out.println("unkwon call");
//            return "index";
//        }
//
//        model.addAttribute("sendUrl", returnUrl);
//        return "checkauth";
//    }

    @RequestMapping(value = "/agentProc")
    public String ssoAgentProc(Model model, HttpServletRequest request) {
        System.out.println("[[[ ssoCheckauth ]]]");

        HttpSession session = request.getSession();

        String resultCode = (String)session.getAttribute("resultCode") == null ? "" : (String)session.getAttribute("resultCode");

        if(resultCode.equals(PropVO.SSO_RESULT_CODE_SUCCESS)) {
            return "agentProc";
        }

        model.addAttribute("error", "agentProc resultCode : " + resultCode);
        return "serviceError";
    }

    @RequestMapping(value = "/sso/idpwLogin")
    public String ssoIdPwLogin(Model model) {
        System.out.println("[[[ ssoIdPwLogin ]]]");

        return "loginForm";
    }


    @RequestMapping(value = "/SSO")
    public String ssoCheckauth2(Model model, HttpServletRequest request) {
        System.out.println("[[[ ssoCheckauth ]]]");

        String resultCode = request.getParameter("resultCode") == null ? "" : request.getParameter("resultCode");
        String secureToken = request.getParameter("secureToken") == null ? "" : request.getParameter("secureToken");
        String secureSessionId = request.getParameter("secureSessionId") == null ? "" : request.getParameter("secureSessionId");
        String clientIp = request.getParameter("clientIp") == null ? "" : request.getParameter("clientIp");

        String resultMessage = "";
        String returnUrl = "";
        String userId = "";

        if(resultCode.equals(PropVO.SSO_RESULT_CODE_SUCCESS) && "".equals(secureToken) == false && "".equals(resultCode) == false) {
            HttpClient httpClient = new HttpClient();
            PostMethod httpPost = new PostMethod();
            httpClient.setConnectionTimeout(Integer.parseInt(PropVO.SSO_CONNECTION_TIMEOUT));
            httpClient.setTimeout(Integer.parseInt(PropVO.SSO_CONNECTION_TIMEOUT));
            try {
                //인증서버에 토큰 검증 및 사용자 정보를 요청하기 위해 httpclient를 사용하여 전달
                httpPost = new PostMethod(PropVO.SSO_AUTH_URL+TOKEN_AUTHORIZATION_URL);

                NameValuePair[] params = {
                        new NameValuePair("secureToken", secureToken),
                        new NameValuePair("secureSessionId", secureSessionId),
                        new NameValuePair("requestData", PropVO.SSO_REQUEST_DATA),
                        new NameValuePair("agentId", PropVO.SSO_AGENT_ID),
                        new NameValuePair("clientIp", clientIp)
                };
                httpPost.setQueryString(params);
                int statusCode = httpClient.executeMethod(httpPost);

                if(statusCode == HttpStatus.SC_OK) {
                    System.out.println("Success!");
                } else {
                    System.out.println("Fail! statusCode : " + statusCode);
                }

                String httpResponse = "";
                BufferedReader rd = new BufferedReader(new InputStreamReader(httpPost.getResponseBodyAsStream(), "UTF-8"));
                try {
                    httpResponse = rd.readLine();
                } catch (IllegalArgumentException e) {
                    System.out.println("failed to Response buffer reader");
                } catch (IOException e) {
                    System.out.println("failed to Response buffer reader");
                } finally {
                    rd.close();
                }

                System.out.println("[httpResponse] : " + httpResponse);
                JSONParser jsonParser = new JSONParser();
                JSONObject jsonObject = (JSONObject) jsonParser.parse(httpResponse);

                //사용자 요청 정보
                JSONObject dataObject = (JSONObject) jsonObject.get("user");
                //결과 코드와 메세지
                resultCode = (String) jsonObject.get("resultCode");
                resultMessage = (String) jsonObject.get("resultMessage");
                //Return URL(인증서버에서 리다이렉션될 주소를 전달)
                returnUrl = (String) jsonObject.get("returnUrl");

                HttpSession httpSession = request.getSession();
                //요청 데이터 정보 추출
                if(PropVO.SSO_RESULT_CODE_SUCCESS.equals(resultCode)) {
                    //검증 성공
                    String[] keys = PropVO.SSO_REQUEST_DATA.split(",");

                    for(int i=0; i<keys.length; i++) {
                        String value = (String) dataObject.get(keys[i]);
                        if(value == null) {
                            continue;
                        }
                        httpSession.setAttribute(keys[i], value);

                        if(keys[i].equals("id")){
                            userId = value;
                        }
                    }
                } else {
                    // SSO 검증 실패 (로그아웃 필요)
                    return PropVO.SSO_ERROR_PAGE;
                }

                //결과 코드와 메세지, 사용자 요청 데이터를 세션에 저장
                httpSession.setAttribute("resultCode", resultCode);
                httpSession.setAttribute("resultMessage", resultMessage);
            } catch (Exception e) {
                System.out.println("[checkauth Exception] : " + e.toString());
                return PropVO.SSO_ERROR_PAGE;
            } finally {
                httpPost.releaseConnection();
            }
        } else {
            System.out.println("unkwon call");
            return "index";
        }

        model.addAttribute("sendUrl", returnUrl);

        // 로그인
        System.out.println("=====> loginProcess start");
        if(userId == null){
            System.out.println("=====> userID is null...");
        }

        HashMap<String, Object> userInfo = accountService.getUserInfo(userId);
        if(userInfo == null){
            System.out.println("=====> userInfo is null... will return LoginForm");
            return PropVO.SSO_IDPW_LOGIN_PAGE;
        }
        HttpSession session = request.getSession();

        session.setAttribute("UID", userInfo.get("UID"));
        session.setAttribute("userID", userInfo.get("ID"));
        session.setAttribute("userName", userInfo.get("NAME"));
        session.setAttribute("userTeam", userInfo.get("TEAM"));
        session.setAttribute("userLevel", userInfo.get("AUTHLEVEL"));
        session.setAttribute("beforeExpiration", "false");
        System.out.println("Session saved. session UserInfo : "+userInfo);

        UsernamePasswordAuthenticationToken token = new UsernamePasswordAuthenticationToken(userId, "96149C0F-C92A-4DED-8949-3D32BD05E2FB");
        token.setDetails(new WebAuthenticationDetails(request));
        Authentication auth = null;
        auth = authenticationManager.authenticate(token);
        SecurityContext securityContext = SecurityContextHolder.getContext();
        securityContext.setAuthentication(auth);
        session.setAttribute(SPRING_SECURITY_CONTEXT_KEY, securityContext);
        System.out.println("login success For Spring Security. will save session");

        String redirectURL = "";

        if("0".equals(userInfo.get("AUTHLEVEL"))){
            redirectURL = "AnalysisRequest";
        }else if("1".equals(userInfo.get("AUTHLEVEL"))){
            redirectURL = "loginForm";
        }else if("2".equals(userInfo.get("AUTHLEVEL"))){
            redirectURL = "AnalysisResults";
        }else{
            redirectURL = "j_spring_security_logout";
        }
        System.out.println("will redirect to : "+redirectURL);

        return "redirect:/" + redirectURL;

    }

}
