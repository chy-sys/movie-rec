-- 将 MovieLens 原生电影（id<=1682）的英文类型统一翻译为中文
UPDATE t_movie
SET genres = REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
    REPLACE(
        genres,
        'Western', '西部'),
        'War', '战争'),
        'Thriller', '惊悚'),
        'Sci-Fi', '科幻'),
        'Romance', '爱情'),
        'Mystery', '悬疑'),
        'Musical', '歌舞'),
        'Horror', '恐怖'),
        'Film-Noir', '黑色'),
        'Fantasy', '奇幻'),
        'Drama', '剧情'),
        'Documentary', '纪录片'),
        'Crime', '犯罪'),
        'Comedy', '喜剧'),
        'Children''s', '儿童'),
        'Animation', '动画'),
        'Adventure', '冒险'),
        'Action', '动作'),
        'unknown', '未知')
WHERE id <= 1682;
