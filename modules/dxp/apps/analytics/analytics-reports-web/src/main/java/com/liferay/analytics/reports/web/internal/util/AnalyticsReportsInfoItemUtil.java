/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.reports.web.internal.util;

import com.liferay.analytics.reports.info.item.AnalyticsReportsInfoItem;
import com.liferay.analytics.reports.info.item.AnalyticsReportsInfoItemRegistry;
import com.liferay.analytics.reports.info.item.ClassNameClassPKInfoItemIdentifier;
import com.liferay.analytics.reports.info.item.provider.AnalyticsReportsInfoItemObjectProvider;
import com.liferay.analytics.reports.web.internal.info.item.provider.util.AnalyticsReportsInfoItemObjectProviderRegistryUtil;
import com.liferay.info.item.InfoItemReference;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.CharPool;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.PortletPreferencesTable;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.PortletPreferencesLocalServiceUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.portlet.ResourceRequest;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author Caio Pinheiro
 */
public class AnalyticsReportsInfoItemUtil {

	public static String getCanonicalURL(
			AnalyticsReportsInfoItemRegistry analyticsReportsInfoItemRegistry,
			ResourceRequest resourceRequest)
		throws PortalException {

		HttpServletRequest httpServletRequest =
			PortalUtil.getHttpServletRequest(resourceRequest);

		InfoItemReference infoItemReference = getInfoItemReference(
			httpServletRequest);

		AnalyticsReportsInfoItem<Object> analyticsReportsInfoItem =
			(AnalyticsReportsInfoItem<Object>)
				analyticsReportsInfoItemRegistry.getAnalyticsReportsInfoItem(
					infoItemReference.getClassName());
		AnalyticsReportsInfoItemObjectProvider<Object>
			analyticsReportsInfoItemObjectProvider =
				(AnalyticsReportsInfoItemObjectProvider<Object>)
					AnalyticsReportsInfoItemObjectProviderRegistryUtil.
						getAnalyticsReportsInfoItemObjectProvider(
							infoItemReference.getClassName());

		if ((analyticsReportsInfoItem == null) ||
			(analyticsReportsInfoItemObjectProvider == null)) {

			throw new NoSuchModelException(
				"No analytics reports info item found for " +
					infoItemReference);
		}

		Object analyticsReportsInfoItemObject =
			analyticsReportsInfoItemObjectProvider.
				getAnalyticsReportsInfoItemObject(infoItemReference);

		if (analyticsReportsInfoItemObject == null) {
			throw new NoSuchModelException(
				"No analytics reports info item object found for " +
					infoItemReference);
		}

		long classPK = getClassPK(httpServletRequest);
		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (!analyticsReportsInfoItem.isShow(analyticsReportsInfoItemObject) &&
			(!Objects.equals(
				infoItemReference.getClassName(), Layout.class.getName()) ||
			 (classPK != themeDisplay.getPlid()) ||
			 !hasResourcePermission(classPK, themeDisplay))) {

			throw new PrincipalException.MustHavePermission(
				themeDisplay.getPermissionChecker(),
				infoItemReference.getClassName(), classPK, ActionKeys.UPDATE);
		}

		String canonicalURL = analyticsReportsInfoItem.getCanonicalURL(
			analyticsReportsInfoItemObject,
			LocaleUtil.fromLanguageId(
				ParamUtil.getString(
					httpServletRequest, "languageId",
					themeDisplay.getLanguageId())));

		if (Validator.isNull(canonicalURL)) {
			throw new NoSuchModelException(
				"No canonical URL found for " + infoItemReference);
		}

		return canonicalURL;
	}

	public static long getClassPK(HttpServletRequest httpServletRequest) {
		long classPK = ParamUtil.getLong(httpServletRequest, "classPK");

		if (classPK == 0) {
			ThemeDisplay themeDisplay =
				(ThemeDisplay)httpServletRequest.getAttribute(
					WebKeys.THEME_DISPLAY);

			return themeDisplay.getPlid();
		}

		return classPK;
	}

	public static InfoItemReference getInfoItemReference(
		HttpServletRequest httpServletRequest) {

		String className = ParamUtil.getString(
			httpServletRequest, "className", Layout.class.getName());
		String classTypeName = ParamUtil.getString(
			httpServletRequest, "classTypeName");

		if (Validator.isNull(classTypeName)) {
			return new InfoItemReference(
				className, getClassPK(httpServletRequest));
		}

		return new InfoItemReference(
			className,
			new ClassNameClassPKInfoItemIdentifier(
				classTypeName, getClassPK(httpServletRequest)));
	}

	public static boolean hasResourcePermission(
		long plid, ThemeDisplay themeDisplay) {

		if (!themeDisplay.isSignedIn() || (plid <= 0)) {
			return false;
		}

		Predicate predicate = null;

		for (String portletName : _resourceNames.keySet()) {
			Predicate portletIdPredicate =
				PortletPreferencesTable.INSTANCE.portletId.like(
					StringUtil.quote(portletName, CharPool.PERCENT));

			if (predicate == null) {
				predicate = portletIdPredicate;
			}
			else {
				predicate = predicate.or(portletIdPredicate);
			}
		}

		List<String> portletIds = PortletPreferencesLocalServiceUtil.dslQuery(
			DSLQueryFactoryUtil.selectDistinct(
				PortletPreferencesTable.INSTANCE.portletId
			).from(
				PortletPreferencesTable.INSTANCE
			).where(
				PortletPreferencesTable.INSTANCE.companyId.eq(
					themeDisplay.getCompanyId()
				).and(
					PortletPreferencesTable.INSTANCE.plid.eq(plid)
				).and(
					Predicate.withParentheses(predicate)
				)
			));

		Set<String> resourceNames = new HashSet<>();

		for (String portletId : portletIds) {
			resourceNames.addAll(_getResourceNames(portletId));
		}

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		for (String resourceName : resourceNames) {
			if (permissionChecker.hasPermission(
					themeDisplay.getScopeGroupId(), resourceName, "0",
					ActionKeys.UPDATE)) {

				return true;
			}
		}

		return false;
	}

	private static List<String> _getResourceNames(String portletId) {
		for (Map.Entry<String, List<String>> entry :
				_resourceNames.entrySet()) {

			if (portletId.contains(entry.getKey())) {
				return entry.getValue();
			}
		}

		return Collections.emptyList();
	}

	private static final Map<String, List<String>> _resourceNames =
		HashMapBuilder.<String, List<String>>put(
			"com_liferay_blogs_web_portlet_BlogsPortlet",
			Arrays.asList("com.liferay.blogs.model.BlogsEntry")
		).put(
			"com_liferay_document_library_web_portlet_DLPortlet",
			Arrays.asList(
				"com.liferay.document.library",
				"com.liferay.document.library.kernel.model.DLFileEntry")
		).put(
			"com_liferay_journal_content_web_portlet_JournalContentPortlet",
			Arrays.asList(
				"com.liferay.journal",
				"com.liferay.journal.model.JournalArticle")
		).build();

}