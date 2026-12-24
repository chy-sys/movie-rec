package com.example.movierec.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("t_rating")
public class Rating {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer userId;

    private Integer movieId;

    private Double rating;

    private Long ts;
}
