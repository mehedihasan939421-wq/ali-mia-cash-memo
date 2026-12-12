package com.alimiacashmemo.app;

import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import java.security.MessageDigest;
import java.util.Locale;

/** Uploads private backup files using a user-authorized, short-lived Drive token. */
final class DriveBackup {
    static final String SCOPE="https://www.googleapis.com/auth/drive.file";
    private static final String START="https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name,size,md5Checksum";
    private DriveBackup(){}
    private static HttpsURLConnection connect(String address,String token,String method)throws IOException{
        URL url=new URL(address);
        if(!"https".equals(url.getProtocol())||!"www.googleapis.com".equalsIgnoreCase(url.getHost()))
            throw new IOException("Unexpected upload endpoint");
        HttpsURLConnection c=(HttpsURLConnection)url.openConnection();
        c.setRequestMethod(method);
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(20000);
        c.setReadTimeout(120000);
        c.setRequestProperty("Authorization","Bearer "+token);
        c.setDoOutput(true);
        return c;
    }
    private static void write(HttpsURLConnection c,byte[] body)throws IOException{
        c.setFixedLengthStreamingMode(body.length);
        try(OutputStream out=c.getOutputStream()){out.write(body);}
    }
    private static JSONObject response(HttpsURLConnection c)throws Exception{
        try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[4096];int n;
            while((n=in.read(buf))!=-1){if(n>65536-out.size())throw new IOException("Unexpected response size");out.write(buf,0,n);}
            return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
        }
    }
    static String checksum(byte[] bytes)throws Exception{
        byte[] digest=MessageDigest.getInstance("MD5").digest(bytes);
        StringBuilder out=new StringBuilder();
        for(byte b:digest)out.append(String.format(Locale.US,"%02x",b&255));
        return out.toString();
    }
    static JSONObject upload(String token,String name,byte[] bytes)throws Exception{
        JSONObject meta=new JSONObject();
        meta.put("name",name);
        meta.put("mimeType","application/json");
        String session;
        HttpsURLConnection start=connect(START,token,"POST");
        try{
            start.setRequestProperty("Content-Type","application/json; charset=UTF-8");
            start.setRequestProperty("X-Upload-Content-Type","application/json");
            start.setRequestProperty("X-Upload-Content-Length",String.valueOf(bytes.length));
            write(start,meta.toString().getBytes(StandardCharsets.UTF_8));
            int status=start.getResponseCode();
            if(status<200||status>=300)throw new IOException("Drive session HTTP "+status);
            session=start.getHeaderField("Location");
            if(session==null||session.isEmpty())throw new IOException("No Drive upload session");
        }finally{start.disconnect();}
        HttpsURLConnection upload=connect(session,token,"PUT");
        try{
            upload.setRequestProperty("Content-Type","application/json");
            write(upload,bytes);
            int status=upload.getResponseCode();
            if(status!=200&&status!=201)throw new IOException("Drive upload HTTP "+status);
            JSONObject result=response(upload);
            if(result.optString("id").isEmpty()||!name.equals(result.optString("name"))||
                result.optLong("size",-1)!=bytes.length||!checksum(bytes).equalsIgnoreCase(result.optString("md5Checksum")))
                throw new IOException("Drive file verification failed");
            return result;
        }finally{upload.disconnect();}
    }
}
