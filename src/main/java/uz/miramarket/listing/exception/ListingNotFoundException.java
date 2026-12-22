package uz.miramarket.listing.exception;

import uz.miramarket.common.exception.ItemNotFoundException;

public class ListingNotFoundException extends ItemNotFoundException {
    public ListingNotFoundException(String message) {
        super(message);
    }
}
