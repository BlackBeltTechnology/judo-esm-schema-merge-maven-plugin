package hu.blackbelt.judo.esm.schema.merge.maven.plugin.execute;

/*-
 * #%L
 * judo-esm-schema-merge-maven-plugin
 * %%
 * Copyright (C) 2018 - 2024 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 * 
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 * 
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.esm.schema.merge.maven.plugin.MavenLog;
import hu.blackbelt.judo.esm.schema.merge.maven.plugin.MavenURIHandler;
import hu.blackbelt.judo.esm.schema.merge.maven.plugin.execute.model.MergeModel;
import hu.blackbelt.epsilon.runtime.execution.ExecutionContext;
import hu.blackbelt.epsilon.runtime.execution.contexts.EolExecutionContext;
import hu.blackbelt.epsilon.runtime.execution.exceptions.ScriptExecutionException;
import hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmUtils;
import lombok.SneakyThrows;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.epsilon.common.util.UriUtil;
import org.eclipse.epsilon.emc.emf.EmfModel;
import org.eclipse.epsilon.eol.exceptions.models.EolModelNotFoundException;
import org.slf4j.Logger;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.URIHandler;
import org.eclipse.epsilon.emc.emf.CachedResourceSet;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static java.lang.Class.forName;

@Mojo(name = "merge-schema", defaultPhase = LifecyclePhase.GENERATE_RESOURCES)
public class MergeSchemaModelsMojo extends AbstractEpsilonMojo {
    public static final String SCRIPT_ROOT = "script/";

    @Parameter(name = "schemaModelFile", readonly = true, required = true, property = "schemaModelFile")
    public File schemaModelFile = null;

    @Parameter(name = "targetModelFile", readonly = true, required = true, property = "targetModelFile")
    public File targetModelFile = null;

    @Parameter(name = "mergeModelFile", readonly = true, required = true, property = "mergeModelFile")
    public File mergeModelFile = null;

    synchronized public void execute() throws MojoExecutionException, MojoFailureException {
        try {

            URIHandler uriHandler = MavenURIHandler.builder()
                    .repoSystem(repoSystem)
                    .repositories(repositories)
                    .repoSession(repoSession).build();

            // Setup resourcehandler used to load metamodels
            ResourceSet  executionResourceSet = new CachedResourceSet();
            executionResourceSet.getURIConverter().getURIHandlers().add(0, uriHandler);

            // Default logger
            Logger log = new MavenLog(getLog());

            EsmModel schemaModel = EsmModel.loadEsmModel(EsmModel.LoadArguments.esmLoadArgumentsBuilder()
                            .file(schemaModelFile)
                    .build());
            EsmModel targetModel = EsmModel.loadEsmModel(EsmModel.LoadArguments.esmLoadArgumentsBuilder()
                    .file(targetModelFile)
                    .build());

            WrappedEmfModelContext schemaModelContext = wrappedEmfModelContextBuilder()
                    .log(log)
                    .name("SCHEMA")
                    .resource(schemaModel.getResource())
                    .build();

            WrappedEmfModelContext targetModelContext = wrappedEmfModelContextBuilder()
                    .log(log)
                    .name("TARGET")
                    .resource(targetModel.getResource())
                    .build();

            MergeModel mergeModel = MergeModel.loadYamlURL(mergeModelFile.toURI().toURL());

            // Execution context
            ExecutionContext executionContext = executionContextBuilder()
                    .log(log)
                    .modelContexts(ImmutableList.of(
                                    schemaModelContext,
                                    targetModelContext
                            )
                    )
                    .injectContexts(ImmutableMap.<String, Object>builder()
                            .put("esmUtils", new EsmUtils())
                            .put("mergeModel", mergeModel)
                            .build()
                    ).build();

            // run the model / metadata loading
            executionContext.load();

            // Use cache
            ((EmfModel) executionContext.getProjectModelRepository()
                    .getModelByName(schemaModelContext.getName())).setCachingEnabled(true);

            URI scriptUri = calculateEsm2PsmTransformationScriptURI();

            EolExecutionContext eolExecutionContext = EolExecutionContext.eolExecutionContextBuilder()
                    .source(UriUtil.resolve("merge.eol", scriptUri))
                    .build();


            // Transformation script
            executionContext.executeProgram(eolExecutionContext);
            executionContext.commit();
            executionContext.close();

            targetModel.saveEsmModel(EsmModel.SaveArguments.esmSaveArgumentsBuilder()
                            .saveOptions(ImmutableMap.builder()
                                    .put(XMLResource.OPTION_DECLARE_XML, Boolean.TRUE)
                                    .put(XMLResource.OPTION_ENCODING, "UTF-8")
                                    .put(XMLResource.OPTION_KEEP_DEFAULT_CONTENT, Boolean.TRUE)
                                    .build()
                            )
                    .file(targetModelFile)
                    .build());

        } catch (IOException | EsmModel.EsmValidationException | ScriptExecutionException | EolModelNotFoundException e) {
            throw new MojoExecutionException("Error", e);
        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    @SneakyThrows(URISyntaxException.class)
    public static URI calculateEsm2PsmTransformationScriptURI() {
        return calculateURI(SCRIPT_ROOT);
    }

    public static URI calculateURI(String path) throws URISyntaxException {
        URI psmRoot = MergeSchemaModelsMojo.class.getProtectionDomain().getCodeSource().getLocation().toURI();
        if (psmRoot.toString().endsWith(".jar")) {
            psmRoot = new URI("jar:" + psmRoot.toString() + "!/" + path);
        } else if (psmRoot.toString().startsWith("jar:bundle:")) {
            psmRoot = new URI(psmRoot.toString().substring(4, psmRoot.toString().indexOf("!")) + path);
        } else {
            psmRoot = new URI(psmRoot.toString() + "/" + path);
        }
        return psmRoot;
    }


}

