package com.example.movierec.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

@Data
@TableName("t_user")
public class User {

    @TableId(type = IdType.INPUT)
    private Integer id;

    private String username;

    @JsonIgnore
    private String password;

    private Integer age;

    private String gender;

    private String occupation;

    private String zipCode;
}
