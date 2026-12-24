CREATE DATABASE IF NOT EXISTS movie_rec DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE movie_rec;

DROP TABLE IF EXISTS t_rating;
DROP TABLE IF EXISTS t_user;
DROP TABLE IF EXISTS t_movie;

CREATE TABLE t_user (
    id          INT          NOT NULL COMMENT 'MovieLens 用户ID',
    username    VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '登录名，导入时生成 user+ID',
    password    VARCHAR(100) NOT NULL DEFAULT '123456' COMMENT '演示密码',
    age         INT          NULL,
    gender      VARCHAR(10)  NULL,
    occupation  VARCHAR(50)  NULL,
    zip_code    VARCHAR(20)  NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE t_movie (
    id           INT          NOT NULL COMMENT 'MovieLens 电影ID',
    title        VARCHAR(255) NOT NULL COMMENT '片名',
    release_date VARCHAR(30)  NULL,
    imdb_url     VARCHAR(255) NULL,
    genres       VARCHAR(255) NULL COMMENT '类型，用 | 分隔',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '电影表';

CREATE TABLE t_rating (
    id       BIGINT NOT NULL AUTO_INCREMENT,
    user_id  INT    NOT NULL,
    movie_id INT    NOT NULL,
    rating   DOUBLE NOT NULL,
    ts       BIGINT NULL COMMENT '评分时间戳（秒）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_movie (user_id, movie_id),
    KEY idx_movie (movie_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评分表';
