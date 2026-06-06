package com.edasm.memory.model;

import java.util.List;

public class MemorySearchResult {

    private List<MemoryItem> items;
    private long totalCount;
    private long queryTimeMs;

    public MemorySearchResult() {
    }

    public MemorySearchResult(List<MemoryItem> items, long totalCount, long queryTimeMs) {
        this.items = items;
        this.totalCount = totalCount;
        this.queryTimeMs = queryTimeMs;
    }

    // --- Getters and Setters ---

    public List<MemoryItem> getItems() {
        return items;
    }

    public void setItems(List<MemoryItem> items) {
        this.items = items;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public long getQueryTimeMs() {
        return queryTimeMs;
    }

    public void setQueryTimeMs(long queryTimeMs) {
        this.queryTimeMs = queryTimeMs;
    }
}
