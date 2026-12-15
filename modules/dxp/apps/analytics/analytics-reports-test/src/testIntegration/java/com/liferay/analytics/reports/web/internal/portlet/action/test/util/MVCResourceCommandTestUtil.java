/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.reports.web.internal.portlet.action.test.util;

import com.liferay.analytics.test.util.AnalyticsCompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.WebKeys;

import java.io.ByteArrayOutputStream;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;

/**
 * @author Caio Pinheiro
 */
public class MVCResourceCommandTestUtil {

	public static void assertServeResourceWithoutUpdatePermission(
			MockLiferayResourceRequest mockLiferayResourceRequest,
			MVCResourceCommand mvcResourceCommand)
		throws Exception {

		Http http = ReflectionTestUtil.getFieldValue(
			mvcResourceCommand, "_http");
		List<String> methodNames = new ArrayList<>();

		try (AnalyticsCompanyConfigurationTemporarySwapper
				analyticsCompanyConfigurationTemporarySwapper =
					new AnalyticsCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser())) {

			ReflectionTestUtil.setFieldValue(
				mvcResourceCommand, "_http",
				ProxyUtil.newProxyInstance(
					Http.class.getClassLoader(), new Class<?>[] {Http.class},
					(proxy, method, arguments) -> {
						methodNames.add(method.getName());

						throw new UnsupportedOperationException();
					}));

			ThemeDisplay themeDisplay =
				(ThemeDisplay)mockLiferayResourceRequest.getAttribute(
					WebKeys.THEME_DISPLAY);

			themeDisplay.setPermissionChecker(
				PermissionThreadLocal.getPermissionChecker());

			ServiceContext serviceContext = new ServiceContext();

			serviceContext.setRequest(
				mockLiferayResourceRequest.getHttpServletRequest());

			ServiceContextThreadLocal.pushServiceContext(serviceContext);

			MockLiferayResourceResponse mockLiferayResourceResponse =
				new MockLiferayResourceResponse();

			mvcResourceCommand.serveResource(
				mockLiferayResourceRequest, mockLiferayResourceResponse);

			ByteArrayOutputStream byteArrayOutputStream =
				(ByteArrayOutputStream)
					mockLiferayResourceResponse.getPortletOutputStream();

			JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
				byteArrayOutputStream.toString());

			Assert.assertTrue(jsonObject.has("error"));

			Assert.assertTrue(methodNames.toString(), methodNames.isEmpty());
		}
		finally {
			ReflectionTestUtil.setFieldValue(mvcResourceCommand, "_http", http);

			ServiceContextThreadLocal.popServiceContext();
		}
	}

}