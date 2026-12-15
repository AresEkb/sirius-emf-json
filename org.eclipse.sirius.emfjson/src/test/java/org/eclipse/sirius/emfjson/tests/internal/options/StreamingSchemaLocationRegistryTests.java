/*******************************************************************************
 * Copyright (c) 2026.
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v2.0 which accompanies this distribution,
 * and is available at https://www.eclipse.org/legal/epl-2.0/
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.sirius.emfjson.tests.internal.options;

import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.*;
import org.eclipse.emf.ecore.resource.impl.*;
import org.eclipse.sirius.emfjson.resource.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

/** Registry precedence and schema-location fallback in both JSON load modes. */
@RunWith(Parameterized.class)
public class StreamingSchemaLocationRegistryTests {
    @Parameters(name = "streaming={0}")
    public static Object[] modes() {
        return new Object[] {false, true};
    }

    private final boolean stream;

    public StreamingSchemaLocationRegistryTests(boolean stream) {
        this.stream = stream;
    }

    private static final String NS = "urn:audit:schema-location";
    private static final String LOCATION = "https://example.invalid/metamodel.ecore";

    private EPackage schema(String classifier) {
        var pkg = EcoreFactory.eINSTANCE.createEPackage();
        pkg.setName("audit"); pkg.setNsPrefix("audit"); pkg.setNsURI(NS);
        var cls = EcoreFactory.eINSTANCE.createEClass(); cls.setName(classifier);
        pkg.getEClassifiers().add(cls);
        return pkg;
    }

    private String document(boolean location) {
        return "{\"json\":{\"version\":\"1.0\",\"encoding\":\"UTF-8\"},"
                + "\"ns\":{\"audit\":\"" + NS + "\"},"
                + (location ? "\"schemaLocation\":{\"" + NS + "\":\"" + LOCATION + "\"}," : "")
                + "\"content\":[{\"eClass\":\"audit:Item\"}]}";
    }

    private Resource load(ResourceSet set, boolean stream, boolean location) throws Exception {
        var resource = new JsonResourceImpl(URI.createURI("sirius:///test"), Map.of());
        set.getResources().add(resource);
        resource.load(new ByteArrayInputStream(document(location).getBytes(StandardCharsets.UTF_8)),
                Map.of(JsonResource.OPTION_STREAMING_LOAD, stream));
        return resource;
    }

    @Test
    public void usesRegisteredPackageWithoutOpeningSchemaLocation() throws Exception {
        var set = new ResourceSetImpl(); var pkg = schema("Item");
        set.getPackageRegistry().put(NS, pkg);
        // No HTTPS/extension factory: loading LOCATION would reproduce the production exception.
        var resource = load(set, stream, true);
        assertTrue(resource.getErrors().isEmpty());
        assertEquals(1, resource.getContents().size());
        assertSame(pkg.getEClassifier("Item"), resource.getContents().getFirst().eClass());
        assertEquals(1, set.getResources().size());
    }

    @Test
    public void schemaLocationCannotReplaceRegisteredPackage() throws Exception {
        var set = new ResourceSetImpl(); var trusted = schema("Item");
        set.getPackageRegistry().put(NS, trusted);
        var conflicting = new ResourceImpl(URI.createURI(LOCATION));
        conflicting.getContents().add(schema("Other")); set.getResources().add(conflicting);
        var resource = load(set, stream, true);
        assertTrue(resource.getErrors().isEmpty());
        assertSame(trusted, set.getPackageRegistry().getEPackage(NS));
        assertSame(trusted.getEClassifier("Item"), resource.getContents().getFirst().eClass());
    }

    @Test
    public void stillLoadsUnregisteredPackageFromSchemaLocation() throws Exception {
        var set = new ResourceSetImpl(); var pkg = schema("Item");
        var localSchema = new ResourceImpl(URI.createURI(LOCATION));
        localSchema.getContents().add(pkg); set.getResources().add(localSchema);
        var resource = load(set, stream, true);
        assertTrue(resource.getErrors().isEmpty());
        assertSame(pkg.getEClassifier("Item"), resource.getContents().getFirst().eClass());
    }

    @Test
    public void stillLoadsDocumentsWithoutSchemaLocation() throws Exception {
        var set = new ResourceSetImpl(); var pkg = schema("Item");
        set.getPackageRegistry().put(NS, pkg);
        var resource = load(set, stream, false);
        assertTrue(resource.getErrors().isEmpty());
        assertSame(pkg.getEClassifier("Item"), resource.getContents().getFirst().eClass());
    }
}
