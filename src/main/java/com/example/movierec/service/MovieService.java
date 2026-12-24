package com.example.movierec.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.movierec.entity.Movie;
import com.example.movierec.mapper.MovieMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class MovieService extends ServiceImpl<MovieMapper, Movie> {

    public Map<Integer, Movie> mapById() {
        Map<Integer, Movie> map = new HashMap<>();
        for (Movie movie : list()) {
            map.put(movie.getId(), movie);
        }
        return map;
    }
}
