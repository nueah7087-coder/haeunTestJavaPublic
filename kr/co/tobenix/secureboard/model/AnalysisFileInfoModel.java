package kr.co.tobenix.secureboard.model;

import org.apache.ibatis.type.Alias;

import java.io.Serializable;

@Alias("AnalysisFileInfo")
public class AnalysisFileInfoModel implements Serializable {
    private String fileName;
    private String fileHash;
    private String fileDir;

    private String key = "";

    private String projectType = "";

    private String desc = "";

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFileHash() {
        return fileHash;
    }

    public void setFileHash(String fileHash) {
        this.fileHash = fileHash;
    }

    public String getFileDir() {
        return fileDir;
    }

    public void setFileDir(String fileDir) {
        this.fileDir = fileDir;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getDesc() {
        return desc;
    }

    public void setDesc(String desc) {
        this.desc = desc;
    }

    public String getProjectType() { return projectType; }

    public void setProjectType(String projectType) { this.projectType = projectType; }
}
