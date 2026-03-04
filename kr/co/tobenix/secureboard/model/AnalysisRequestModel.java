package kr.co.tobenix.secureboard.model;

import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.util.List;

@Alias("AnalysisRequest")
public class AnalysisRequestModel implements Serializable {

    private String csrNo;


    private String hashNo;


    private String requestDiv;


    private String userID;


    private String userName;


    private String isAnalyzableExtensionFilter;

    public String getRequestDiv() {
        return requestDiv;
    }

    public void setRequestDiv(String requestDiv) {
        this.requestDiv = requestDiv;
    }

    public String getCsrNo() {
        return csrNo;
    }

    public void setCsrNo(String csrNo) {
        this.csrNo = csrNo;
    }

    public String getUserID() {
        return userID;
    }

    public void setUserID(String userID) {
        this.userID = userID;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getHashNo() {
        return hashNo;
    }

    public void setHashNo(String hashNo) {
        this.hashNo = hashNo;
    }

    private List<AnalysisFileInfoModel> analysisFileInfoModels;

    public List<AnalysisFileInfoModel> getAnalysisFileInfoModels() {
        return analysisFileInfoModels;
    }

    public void setAnalysisFileInfoModels(List<AnalysisFileInfoModel> analysisFileInfoModels) {
        this.analysisFileInfoModels = analysisFileInfoModels;
    }

    public String getIsAnalyzableExtensionFilter(){
        return isAnalyzableExtensionFilter;
    }

    public void setIsAnalyzableExtensionFilter(String isAnalyzableExtensionFilter){
        this.isAnalyzableExtensionFilter = isAnalyzableExtensionFilter;
    }
}
