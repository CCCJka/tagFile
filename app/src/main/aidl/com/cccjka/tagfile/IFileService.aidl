package com.cccjka.tagfile;

interface IFileService {
    List<String> listFiles(String path);
    boolean deleteFile(String path);
    boolean renameFile(String oldPath, String newPath);
}