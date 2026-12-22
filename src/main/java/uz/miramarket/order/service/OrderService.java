package uz.miramarket.order.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.order.api.CreateOrderRequest;
import uz.miramarket.order.api.DisputeRequest;
import uz.miramarket.order.api.OrderResponse;
import uz.miramarket.order.api.ResolveDisputeRequest;

@Service
public class OrderService {

    public OrderResponse create(CreateOrderRequest request, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public Page<OrderResponse> getMine(String side, Pageable pageable, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse getById(Long id, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse deliver(Long id, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse confirm(Long id, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse dispute(Long id, DisputeRequest request, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public Page<OrderResponse> getByStatus(String status, Pageable pageable) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse resolve(Long id, ResolveDisputeRequest request, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }
}
