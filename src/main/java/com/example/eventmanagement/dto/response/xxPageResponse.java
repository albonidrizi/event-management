package com.example.eventmanagement.dto.response;

import java.util.List;

/**
 * Response DTO generic që përdoret për pagination.
 *
 * Mund të përmbajë lloje të ndryshme objektesh, për shembull:
 * PageResponse<EventResponse>
 * PageResponse<ParticipantResponse>
 *
 * @param <T> lloji i objekteve që përmban faqja
 */
public class xxPageResponse<T> {

    private List<T> items;
    private int page;
    private int size;
    private long totalItems;
    private int totalPages;

    public xxPageResponse() {
    }

    public xxPageResponse(List<T> items, int page, int size, long totalItems) {
        this.items = items;
        this.page = page;
        this.size = size;
        this.totalItems = totalItems;
        this.totalPages = (int) Math.ceil((double) totalItems / size);
    }

    public List<T> getItems() {
        return items;
    }

    public void setItems(List<T> items) {
        this.items = items;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(long totalItems) {
        this.totalItems = totalItems;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}
