package com.example.movierec.algorithm;

/**
 * 相似邻居：id 在物品维度表示电影ID，在用户维度表示用户ID。
 */
public record Neighbor(int id, double similarity) {
}
