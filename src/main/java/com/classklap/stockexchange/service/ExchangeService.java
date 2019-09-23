package com.classklap.stockexchange.service;

import com.classklap.stockexchange.common.Helper;
import com.classklap.stockexchange.model.Exchange;
import com.classklap.stockexchange.model.ExchangeResponse;
import com.classklap.stockexchange.model.QtyValue;
import com.classklap.stockexchange.repository.ExchangeReository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ExchangeService {

    private ExchangeReository exchangeReository;

    public ExchangeService() {
    }

    @Autowired
    public ExchangeService(ExchangeReository exchangeReository) {
        this.exchangeReository = exchangeReository;
    }

    public ResponseEntity buyOrSell(Exchange exchangeRequest) {
        if (!isSeller(exchangeRequest)) {
            return new ResponseEntity<>(buy(exchangeRequest), HttpStatus.ACCEPTED);
        } else {
            return new ResponseEntity<>(sell(exchangeRequest), HttpStatus.CREATED);
        }
    }

    private List<ExchangeResponse> buy(Exchange exchangeRequest) {
        List<Exchange> exchanges = exchangeReository.findAllExchangesForBuy(exchangeRequest.getStock(),
                exchangeRequest.getPrice(), String.valueOf(exchangeRequest.getAction()));
        List<Exchange> sortedExchanges = exchanges.stream().sorted(Comparator.comparing(Exchange::getPrice)
                .thenComparing(Exchange::getTime)).collect(Collectors.toList());
        return updateOrderBook(sortedExchanges, exchangeRequest);
    }

    private Exchange sell(Exchange exchangeRequest) {
        return exchangeReository.save(exchangeRequest);
    }

    private List<ExchangeResponse> updateOrderBook(List<Exchange> exchanges, Exchange exchangeRequest) {
        Long qty = exchangeRequest.getQuantity();
        List<ExchangeResponse> exchangeResponses = new ArrayList<>();
        for (Exchange exchangeRecord : exchanges) {
            QtyValue qtyValue = Helper.calculateQty(exchangeRecord.getQuantity(), qty);
            qty = qtyValue.getRequestQty();
            exchangeResponses.add(new ExchangeResponse(exchangeRecord.getOrderId(), qtyValue.getBuyedItems(), exchangeRecord.getPrice(), exchangeRequest.getOrderId()));
            if (qtyValue.getRecordQty() == 0) {
                exchangeReository.deleteById(exchangeRecord.getOrderId());
            } else {
                exchangeReository.save(new Exchange(exchangeRecord.getOrderId(), exchangeRecord.getTime(),
                        exchangeRecord.getStock(), exchangeRecord.getAction(), qtyValue.getRecordQty(), exchangeRecord.getPrice()));
            }
            if (qty == 0) {
                break;
            }
        }
        return exchangeResponses;
    }

    private Boolean isSeller(Exchange exchange) {
        return exchange.getAction().getAction().equals("sell");
    }

    public ResponseEntity getOrders() {
        return new ResponseEntity<>(exchangeReository.findAll(), HttpStatus.OK);
    }

}
