package uz.miramarket.catalog.category.exception;

import uz.miramarket.common.exception.ItemNotFoundException;

public class CategoryNotFoundException extends ItemNotFoundException {
    public CategoryNotFoundException(String message) {
        super(message);
    }
}
