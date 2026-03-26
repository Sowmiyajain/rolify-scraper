package com.rolify;

public class Job {
    private String date;
    private String company;
    private String title;
    private String location;
    private String url;
    private String source;

    public Job(String date, String company, String title, String location, String url, String source) {
        this.date     = date;
        this.company  = company;
        this.title    = title;
        this.location = location;
        this.url      = url;
        this.source   = source;
    }

    public String getDate()     { return date; }
    public String getCompany()  { return company; }
    public String getTitle()    { return title; }
    public String getLocation() { return location; }
    public String getUrl()      { return url; }
    public String getSource()   { return source; }

    @Override
    public String toString() {
        return String.format("[%s] %s @ %s | %s | %s", source, title, company, location, date);
    }
}