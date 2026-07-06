package com.lingque.geo.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.wallet.entity.TransactionEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TransactionMapper extends BaseMapper<TransactionEntity> {
}
