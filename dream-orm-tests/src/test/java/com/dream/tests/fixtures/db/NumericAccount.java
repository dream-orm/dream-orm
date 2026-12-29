package com.dream.tests.fixtures.db;

import com.dream.system.annotation.Column;
import com.dream.system.annotation.Table;
import com.dream.template.annotation.validate.Max;
import com.dream.template.annotation.validate.Min;
import com.dream.template.annotation.validate.Range;

import java.math.BigDecimal;

@Table("numeric_account")
public class NumericAccount {
    @Column("score")
    @Min(msg = "score min", value = 0)
    @Max(msg = "score max", value = 10)
    private Integer score;

    @Column("quota")
    @Range(msg = "quota range", min = 1, max = 100)
    private Long quota;

    @Column("amount")
    @Min(msg = "amount min", value = 1.5D)
    private BigDecimal amount;

    public NumericAccount() {
    }

    public NumericAccount(Integer score, Long quota, BigDecimal amount) {
        this.score = score;
        this.quota = quota;
        this.amount = amount;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public Long getQuota() {
        return quota;
    }

    public void setQuota(Long quota) {
        this.quota = quota;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
