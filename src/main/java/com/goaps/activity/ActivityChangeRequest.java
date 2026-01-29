package com.goaps.activity;

import lombok.Data;

@Data
public class ActivityChangeRequest {
    private Integer id;
    private String name;
    private String description;
    private Integer duration;
    private Integer position;
    private  String imageName;
}