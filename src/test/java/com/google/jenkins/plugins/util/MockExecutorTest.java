/*
 * Copyright 2013 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.google.jenkins.plugins.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.google.api.client.googleapis.services.json.AbstractGoogleJsonClient;
import com.google.api.client.googleapis.services.json.AbstractGoogleJsonClientRequest;
import com.google.common.base.Predicates;
import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

/** Tests for the {@link MockExecutor}. */
public class MockExecutorTest {

    @Mock
    private AbstractGoogleJsonClientRequest<String> mockRequest;

    private static class FakeRequest extends AbstractGoogleJsonClientRequest<String> {
        private FakeRequest(AbstractGoogleJsonClient client, String s, String t, Object o) {
            super(client, s, t, o, String.class);
        }
    }
    ;

    @Mock
    private FakeRequest otherMockRequest;

    private static final String theString = "tHe StRiNg!";
    private static final String theOtherString = "tHe OtHeR sTrInG!";

    private MockExecutor executor = new MockExecutor();

    @BeforeEach
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
    }

    @AfterEach
    public void verifySawAll() {
        assertTrue(executor.sawAll());
    }

    @Test
    public void testEmpty() throws Exception {
        try {
            IllegalStateException exception =
                    assertThrows(IllegalStateException.class, () -> executor.execute(mockRequest));
            assertTrue(exception.getMessage().contains("Unexpected request"));
        } finally {
            assertTrue(executor.sawUnexpected());
        }
    }

    @Test
    public void testFailingPredicate() throws Exception {
        // Make sure that when a false predicate occurs, we throw
        // an exception
        executor.when(
                mockRequest.getClass(),
                theOtherString,
                Predicates.<AbstractGoogleJsonClientRequest<String>>alwaysFalse());

        try {
            IllegalStateException exception =
                    assertThrows(IllegalStateException.class, () -> executor.execute(mockRequest));
            assertTrue(exception.getMessage().contains("User predicate"));
        } finally {
            assertTrue(executor.sawUnexpected());
        }
    }

    @Test
    public void testWhen() throws Exception {
        executor.when(mockRequest.getClass(), theOtherString);

        assertEquals(theOtherString, executor.execute(mockRequest));
        assertFalse(executor.sawUnexpected());
    }

    @Test
    public void testOutOfOrder() throws Exception {
        executor.when(otherMockRequest.getClass(), theOtherString);

        IllegalStateException exception =
                assertThrows(IllegalStateException.class, () -> executor.execute(mockRequest));
        assertTrue(exception.getMessage().contains("out of order"));
    }

    private static final class MyException extends IOException {
        public MyException(String message) {
            super(message);
        }
    }

    @Test
    public void testThrowWhen() throws Exception {
        executor.throwWhen(mockRequest.getClass(), new MyException(theString));

        try {
            MyException exception = assertThrows(MyException.class, () -> executor.execute(mockRequest));
            assertTrue(exception.getMessage().contains(theString));
        } finally {
            assertFalse(executor.sawUnexpected());
        }
    }

    @Test
    public void testPassThruWhen() throws Exception {
        when(mockRequest.getJsonContent()).thenReturn(theString);
        executor.passThruWhen(mockRequest.getClass());

        try {
            assertEquals(theString, executor.execute(mockRequest));
        } finally {
            assertFalse(executor.sawUnexpected());
        }
    }
}
