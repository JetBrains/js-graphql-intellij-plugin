package com.intellij.lang.jsgraphql.microservices

import com.intellij.microservices.endpoints.EndpointsProvider
import com.intellij.microservices.endpoints.ModuleEndpointsFilter
import com.intellij.openapi.application.EDT
import com.intellij.openapi.application.smartReadAction
import com.intellij.platform.testFramework.junit5.codeInsight.fixture.codeInsightFixture
import com.intellij.platform.testFramework.junit5.codeInsight.fixture.codeInsightProjectFixture
import com.intellij.psi.PsiFile
import com.intellij.testFramework.IndexingTestUtil
import com.intellij.testFramework.PsiTestUtil
import com.intellij.testFramework.common.timeoutRunBlocking
import com.intellij.testFramework.junit5.TestApplication
import com.intellij.testFramework.junit5.fixture.moduleFixture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@TestApplication
class GraphQLEndpointsProviderTest {
  private val projectFixture = codeInsightProjectFixture()
  private val myFixture by codeInsightFixture(projectFixture)
  private val webModuleFixture = projectFixture.moduleFixture("web")

  @Test
  fun testModuleWithoutSourceRoots(): Unit = timeoutRunBlocking {
    val project = projectFixture.get()
    val webModule = webModuleFixture.get()
    val schemaFile = withContext(Dispatchers.EDT) {
      val schemaFile = myFixture.addFileToProject(
        "web/schema.graphql",
        "type Query { hello: String }",
      ).virtualFile
      PsiTestUtil.addContentRoot(webModule, schemaFile.parent)
      schemaFile
    }
    IndexingTestUtil.suspendUntilIndexesAreReady(project)

    val provider = EndpointsProvider.EP_NAME.extensionList.single { it.presentation.queryTag == "GraphQL" }
    val groupFiles = smartReadAction(project) {
      provider.getEndpointGroups(
        project,
        ModuleEndpointsFilter(webModule, false, false),
      ).map { (it as PsiFile).virtualFile }
    }
    assertEquals(listOf(schemaFile), groupFiles)
  }
}
