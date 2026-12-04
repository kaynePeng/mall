package com.mall.service.marketing;

import com.mall.dto.AdminSeckillReq;
import com.mall.dto.AdminSeckillVO;

import java.util.List;

public interface AdminSeckillService {

    List<AdminSeckillVO> list();

    Long save(AdminSeckillReq req);

    void updateStatus(Long id, Integer status);

    void delete(Long id);
}
