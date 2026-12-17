package com.dream.tests.template;

import com.dream.template.annotation.Conditional;
import com.dream.template.annotation.Order;
import com.dream.template.annotation.Sort;
import com.dream.template.condition.BetweenCondition;
import com.dream.template.condition.EqCondition;
import com.dream.template.util.ConditionObject;
import com.dream.template.util.SortObject;
import com.dream.template.util.TemplateUtil;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class TemplateMetadataTest {

    @Test
    void readsConditionalColumnsFlagsAndConditionTypes() {
        List<ConditionObject> conditions = TemplateUtil.getCondition(Query.class);
        Map<String, ConditionObject> byField = conditions.stream()
                .collect(Collectors.toMap(item -> item.getField().getName(), Function.identity()));

        assertEquals(2, conditions.size());
        ConditionObject name = byField.get("name");
        assertEquals("name", name.getColumn());
        assertTrue(name.isFilterNull());
        assertFalse(name.isOr());
        assertSame(EqCondition.class, name.getCondition().getClass());

        ConditionObject createdAt = byField.get("createdAt");
        assertEquals("created_at", createdAt.getColumn());
        assertFalse(createdAt.isFilterNull());
        assertTrue(createdAt.isOr());
        assertSame(BetweenCondition.class, createdAt.getCondition().getClass());
    }

    @Test
    void readsSortColumnsAndOrderTypes() {
        List<SortObject> sorts = TemplateUtil.getSort(Query.class);
        Map<String, SortObject> byProperty = sorts.stream()
                .collect(Collectors.toMap(SortObject::getProperty, Function.identity()));

        assertEquals(2, sorts.size());
        assertEquals("created_at", byProperty.get("created_at").getProperty());
        assertEquals("desc", byProperty.get("created_at").getOrderType());
        assertEquals("nameOrder", byProperty.get("nameOrder").getProperty());
        assertEquals("asc", byProperty.get("nameOrder").getOrderType());
    }

    @Test
    void returnsEmptyListsWhenNoTemplateMetadataExists() {
        assertTrue(TemplateUtil.getCondition(Plain.class).isEmpty());
        assertTrue(TemplateUtil.getSort(Plain.class).isEmpty());
        assertEquals("asc", Order.ASC.getOrderType());
        assertEquals("desc", Order.DESC.getOrderType());
    }

    static class Query {
        @Conditional(EqCondition.class)
        private String name;

        @Conditional(column = "created_at", nullFlag = false, or = true,
                value = BetweenCondition.class)
        private List<Integer> createdAt;

        @Sort(column = "created_at", value = Order.DESC)
        private String createdAtOrder;

        @Sort
        private String nameOrder;
    }

    static class Plain {
        private String value;
    }
}
