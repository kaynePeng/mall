package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.CartAddReq;
import com.mall.dto.CartItemVO;
import com.mall.dto.CartUpdateReq;
import com.mall.security.UserContext;
import com.mall.service.cart.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "购物车")
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @Operation(summary = "购物车列表")
    @GetMapping("/list")
    public Result<List<CartItemVO>> list() {
        return Result.ok(cartService.list(UserContext.requireUserId()));
    }

    @Operation(summary = "加入购物车")
    @PostMapping("/add")
    public Result<Map<String, String>> add(@RequestBody @Valid CartAddReq req) {
        return Result.ok(Map.of("id", cartService.add(UserContext.requireUserId(), req)));
    }

    @Operation(summary = "修改数量或勾选状态")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid CartUpdateReq req) {
        cartService.update(UserContext.requireUserId(), id, req);
        return Result.ok();
    }

    @Operation(summary = "删除购物车条目")
    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        cartService.remove(UserContext.requireUserId(), id);
        return Result.ok();
    }
}
