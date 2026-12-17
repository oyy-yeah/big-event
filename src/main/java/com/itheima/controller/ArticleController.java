package com.itheima.controller;

import com.itheima.pojo.Article;
import com.itheima.pojo.PageBean;
import com.itheima.pojo.Result;
import com.itheima.service.ArticleSrevice;
import com.itheima.utils.JwtUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/article")
public class ArticleController {
    @Autowired
    private ArticleSrevice articleSrevice;
    //新增文章列表
    @PostMapping
    public Result add(@RequestBody @Validated Article article){
        articleSrevice.add(article);
        return Result.success();
    }

    //更新文章列表
    @PutMapping
    public Result update(@RequestBody @Validated Article article){
        articleSrevice.update(article);
        return Result.success();
    }

    //查询文章列表
    @GetMapping
    public Result<PageBean<Article>> list(
            Integer pageNum,
            Integer pageSize,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) String state
    ){
        PageBean<Article> pb = articleSrevice.list(pageNum,pageSize,categoryId,state);
        return Result.success(pb);
    }

    //删除文章列表
    @DeleteMapping
    public Result delete(Integer id){
        articleSrevice.delete(id);
        return Result.success();
    }

}
