package com.example.movierec.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.movierec.entity.Rating;
import com.example.movierec.mapper.RatingMapper;
import org.springframework.stereotype.Service;

@Service
public class RatingService extends ServiceImpl<RatingMapper, Rating> {

    /**
     * 新增或更新一条评分（同一用户对同一电影只保留一条）。
     */
    public Rating upsert(Integer userId, Integer movieId, Double rating) {
        Rating existing = getOne(new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUserId, userId)
                .eq(Rating::getMovieId, movieId), false);
        long now = System.currentTimeMillis() / 1000;
        if (existing == null) {
            Rating r = new Rating();
            r.setUserId(userId);
            r.setMovieId(movieId);
            r.setRating(rating);
            r.setTs(now);
            save(r);
            return r;
        }
        existing.setRating(rating);
        existing.setTs(now);
        updateById(existing);
        return existing;
    }
}
