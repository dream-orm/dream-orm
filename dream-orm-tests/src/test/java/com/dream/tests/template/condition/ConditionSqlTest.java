package com.dream.tests.template.condition;

import com.dream.template.condition.*;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class ConditionSqlTest {

    private static Stream<Arguments> markerConditions() {
        return Stream.of(
                arguments(new EqCondition(), "`display_name`=@arg(name)"),
                arguments(new NeqCondition(), "`display_name`<>@arg(name)"),
                arguments(new GtCondition(), "`display_name`>@arg(name)"),
                arguments(new GeqCondition(), "`display_name`>=@arg(name)"),
                arguments(new LtCondition(), "`display_name`<@arg(name)"),
                arguments(new LeqCondition(), "`display_name`<=@arg(name)"),
                arguments(new ContainsCondition(),
                        "`display_name` like concat('%',@arg(name),'%')"),
                arguments(new StartWithCondition(),
                        "`display_name` like concat(@arg(name),'%')"),
                arguments(new EndWithCondition(),
                        "`display_name` like concat('%',@arg(name))"),
                arguments(new InStrCondition(),
                        "FIND_IN_SET(@arg(name),`display_name`)>0"),
                arguments(new NullCondition(), "`display_name` is null"),
                arguments(new NotNullCondition(), "`display_name` is not null")
        );
    }

    private static Stream<Arguments> collectionConditions() {
        return Stream.of(
                arguments(new InCondition(), "`display_name` in (@foreach(ids))"),
                arguments(new NotInCondition(), "`display_name` not in (@foreach(ids))")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("markerConditions")
    void buildsMarkerConditions(Condition condition, String expected) throws Exception {
        assertEquals(expected, condition.getCondition("display_name", field("name")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("collectionConditions")
    void buildsCollectionConditions(Condition condition, String expected) throws Exception {
        assertEquals(expected, condition.getCondition("display_name", field("ids")));
    }

    @Test
    void betweenRequiresACollectionOrArrayField() throws Exception {
        Field ids = field("ids");

        assertEquals(
                "@between(`created_at`,ids)",
                new BetweenCondition().getCondition("created_at", ids)
        );
        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> new BetweenCondition().getCondition("created_at", field("name"))
        );
        assertEquals("between字段类型必须是集合或数组", exception.getMessage());
    }

    private Field field(String name) throws Exception {
        return Query.class.getDeclaredField(name);
    }

    static class Query {
        private String name;
        private Collection<Long> ids;
    }
}
