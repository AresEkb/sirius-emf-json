/*******************************************************************************
 * Copyright (c) 2026 Denis Nikiforov.
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v2.0 which accompanies this distribution,
 * and is available at https://www.eclipse.org/legal/epl-2.0/
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.sirius.emfjson.tests.internal.options;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.sirius.emfjson.resource.JsonResourceImpl;
import org.junit.Test;

/** Tests that JSON parsing failures are exposed through the resource load contract. */
public class ResourceLoadErrorTests {
    @Test
    public void reportsMalformedJsonAsIOException() {
        URI uri = URI.createURI("sirius:///malformed-json");
        JsonResourceImpl resource = new JsonResourceImpl(uri, Map.of());
        byte[] malformed = "{\"content\":[".getBytes(StandardCharsets.UTF_8);
        IOException failure = assertThrows(IOException.class,
                () -> resource.load(new ByteArrayInputStream(malformed), Map.of()));
        assertNotNull(failure.getCause());
        assertTrue(failure.getMessage().contains(uri.toString()));
    }
}
