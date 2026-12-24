package com.example.movierec.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("t_movie")
public class Movie {

    @TableId(type = IdType.INPUT)
    private Integer id;

    private String title;

    private String releaseDate;

    private String imdbUrl;

    private String genres;
}
