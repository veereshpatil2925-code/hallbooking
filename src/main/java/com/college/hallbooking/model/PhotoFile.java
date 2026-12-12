package com.college.hallbooking.model;

import jakarta.persistence.*;

// The picture itself (its bytes), kept in the database.
// The free hosting deletes files on its disk at every restart, but the database keeps everything.
@Entity
@Table(name = "photo_files")
public class PhotoFile {

    // Same name as HallPhoto.fileName, for example "3f2a...c1.jpg"
    @Id
    @Column(length = 100)
    private String fileName;

    @Column(length = 40)
    private String contentType;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(columnDefinition = "LONGBLOB")
    private byte[] data;

    public PhotoFile() {}

    public PhotoFile(String fileName, String contentType, byte[] data) {
        this.fileName = fileName;
        this.contentType = contentType;
        this.data = data;
    }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public byte[] getData() { return data; }
    public void setData(byte[] data) { this.data = data; }
}
