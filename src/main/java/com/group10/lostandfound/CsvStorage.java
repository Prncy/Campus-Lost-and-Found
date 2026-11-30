package com.group10.lostandfound;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** CSV persistence for users and reports. Every data field is Base64 encoded. */
public class CsvStorage {
    private final Path usersFile, reportsFile;
    private static final String USERS_HEADER="userId,fullName,email,role,salt,passwordHash,approved";
    private static final String REPORTS_HEADER="reportId,ownerUserId,itemName,category,colour,location,date,description,reportType,status";

    public CsvStorage(){ this(Paths.get("users.csv"),Paths.get("reports.csv")); }
    public CsvStorage(Path usersFile, Path reportsFile){this.usersFile=usersFile;this.reportsFile=reportsFile;}
    private String enc(String s){return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));}
    private String dec(String s){return new String(Base64.getDecoder().decode(s),StandardCharsets.UTF_8);}
    private String join(String... values){StringJoiner j=new StringJoiner(",");for(String v:values)j.add(enc(v==null?"":v));return j.toString();}
    private List<String> decodeLine(String line){List<String> v=new ArrayList<>();for(String p:line.split(",",-1))v.add(dec(p));return v;}
    private void ensureFile(Path p,String header)throws IOException{
        Path parent=p.toAbsolutePath().getParent();if(parent!=null)Files.createDirectories(parent);
        if(Files.notExists(p))Files.write(p,Collections.singletonList(header),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
    }

    public List<User> loadUsers() throws IOException {
        ensureFile(usersFile,USERS_HEADER); List<User> result=new ArrayList<>();
        List<String> lines=Files.readAllLines(usersFile,StandardCharsets.UTF_8);
        for(int i=1;i<lines.size();i++){
            if(lines.get(i).trim().isEmpty())continue;
            try{
                List<String> v=decodeLine(lines.get(i));
                if(v.size()!=6 && v.size()!=7)throw new IllegalArgumentException("Unexpected column count");
                User.Role role=User.Role.valueOf(v.get(3));
                // Legacy six-column records: existing admins are treated as approved to avoid lockout.
                boolean approved=v.size()==7?Boolean.parseBoolean(v.get(6)):role==User.Role.COORDINATOR_ADMIN;
                if(v.size()==7 && !("true".equalsIgnoreCase(v.get(6))||"false".equalsIgnoreCase(v.get(6))))
                    throw new IllegalArgumentException("Invalid approved value");
                result.add(new User(v.get(0),v.get(1),v.get(2),role,v.get(4),v.get(5),approved));
            }catch(Exception ex){System.err.println("Skipping invalid users.csv row "+(i+1)+": "+ex.getMessage());}
        }
        return result;
    }
    public List<Report> loadReports() throws IOException {
        ensureFile(reportsFile,REPORTS_HEADER);List<Report> result=new ArrayList<>();
        List<String> lines=Files.readAllLines(reportsFile,StandardCharsets.UTF_8);
        for(int i=1;i<lines.size();i++){
            if(lines.get(i).trim().isEmpty())continue;
            try{List<String> v=decodeLine(lines.get(i));if(v.size()!=10)throw new IllegalArgumentException("Unexpected column count");
                result.add(new Report(v.get(0),v.get(1),v.get(2),v.get(3),v.get(4),v.get(5),v.get(6),v.get(7),v.get(8),Report.Status.valueOf(v.get(9))));
            }catch(Exception ex){System.err.println("Skipping invalid reports.csv row "+(i+1)+": "+ex.getMessage());}
        }return result;
    }
    public void saveUsers(List<User> users)throws IOException{
        List<String> lines=new ArrayList<>();lines.add(USERS_HEADER);
        for(User u:users)lines.add(join(u.getUserId(),u.getFullName(),u.getEmail(),u.getRole().name(),u.getSalt(),u.getPasswordHash(),Boolean.toString(u.isApproved())));
        atomicWrite(usersFile,lines);
    }
    public void saveReports(List<Report> reports)throws IOException{
        List<String> lines=new ArrayList<>();lines.add(REPORTS_HEADER);
        for(Report r:reports)lines.add(join(r.getReportId(),r.getOwnerUserId(),r.getItemName(),r.getCategory(),r.getColour(),r.getLocation(),r.getDate(),r.getDescription(),r.getReportType(),r.getStatus().name()));
        atomicWrite(reportsFile,lines);
    }
    private void atomicWrite(Path target,List<String> lines)throws IOException{
        Path parent=target.toAbsolutePath().getParent();if(parent!=null)Files.createDirectories(parent);
        Path temp=target.resolveSibling(target.getFileName()+".tmp");
        Files.write(temp,lines,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
        try{Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException ex){Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);}
    }
}
