package org.example.binancetracker.mapper;

import org.example.binancetracker.client.dto.BinanceAvgPriceResponse;
import org.example.binancetracker.dto.PageResponse;
import org.example.binancetracker.dto.PriceDto;
import org.example.binancetracker.entity.CryptoPrice;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

@Mapper(componentModel = "spring")
public interface PriceMapper {

    PriceDto toDto(CryptoPrice entity);

    List<PriceDto> toDtoList(List<CryptoPrice> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "symbol", source = "symbol")
    @Mapping(target = "price", source = "response.price")
    @Mapping(target = "fetchedAt", source = "fetchedAt")
    CryptoPrice toEntity(BinanceAvgPriceResponse response, String symbol, Instant fetchedAt);

    default PageResponse<PriceDto> toPageResponse(Page<CryptoPrice> page) {
        return new PageResponse<>(
                toDtoList(page.getContent()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.hasNext()
        );
    }
}
