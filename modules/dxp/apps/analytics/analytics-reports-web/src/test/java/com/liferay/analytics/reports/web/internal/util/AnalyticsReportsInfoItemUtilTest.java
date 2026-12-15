/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.reports.web.internal.util;

import com.liferay.analytics.reports.info.item.AnalyticsReportsInfoItem;
import com.liferay.analytics.reports.info.item.AnalyticsReportsInfoItemRegistry;
import com.liferay.analytics.reports.info.item.provider.AnalyticsReportsInfoItemObjectProvider;
import com.liferay.analytics.reports.web.internal.info.item.provider.util.AnalyticsReportsInfoItemObjectProviderRegistryUtil;
import com.liferay.info.item.InfoItemReference;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.PortletPreferencesLocalServiceUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.ResourceRequest;

import java.util.Collections;
import java.util.Locale;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Caio Pinheiro
 */
public class AnalyticsReportsInfoItemUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		PermissionThreadLocal.setPermissionChecker(_permissionChecker);

		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_frameworkUtilMockedStatic.when(
			() -> FrameworkUtil.getBundle(Mockito.any())
		).thenReturn(
			bundleContext.getBundle()
		);

		_analyticsReportsInfoItemObjectProviderRegistryUtilMockedStatic =
			Mockito.mockStatic(
				AnalyticsReportsInfoItemObjectProviderRegistryUtil.class);

		_analyticsReportsInfoItemObjectProviderRegistryUtilMockedStatic.when(
			() ->
				AnalyticsReportsInfoItemObjectProviderRegistryUtil.
					getAnalyticsReportsInfoItemObjectProvider(
						Layout.class.getName())
		).thenReturn(
			_analyticsReportsInfoItemObjectProvider
		);

		Mockito.doReturn(
			_analyticsReportsInfoItem
		).when(
			_analyticsReportsInfoItemRegistry
		).getAnalyticsReportsInfoItem(
			Layout.class.getName()
		);

		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.isAvailableLocale(Mockito.any(Locale.class))
		).thenReturn(
			true
		);

		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(language);

		Mockito.when(
			_portal.getHttpServletRequest(_resourceRequest)
		).thenReturn(
			_mockHttpServletRequest
		);

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(_portal);

		_portletPreferencesLocalServiceUtilMockedStatic.when(
			() -> PortletPreferencesLocalServiceUtil.dslQuery(Mockito.any())
		).thenReturn(
			Collections.emptyList()
		);

		Mockito.when(
			_themeDisplay.getPermissionChecker()
		).thenReturn(
			_permissionChecker
		);

		Mockito.when(
			_themeDisplay.getPlid()
		).thenReturn(
			_PLID
		);

		Mockito.when(
			_themeDisplay.getScopeGroupId()
		).thenReturn(
			_SCOPE_GROUP_ID
		);

		Mockito.when(
			_themeDisplay.isSignedIn()
		).thenReturn(
			true
		);

		_mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _themeDisplay);
	}

	@After
	public void tearDown() {
		_analyticsReportsInfoItemObjectProviderRegistryUtilMockedStatic.close();
		_frameworkUtilMockedStatic.close();
		_portletPreferencesLocalServiceUtilMockedStatic.close();

		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);
	}

	@Test
	public void testGetCanonicalURL() throws Exception {
		Layout layout = _setUpLayout(RandomTestUtil.randomLong());

		Mockito.when(
			_analyticsReportsInfoItem.isShow(layout)
		).thenReturn(
			true
		);

		String canonicalURL = _setUpCanonicalURL(layout, LocaleUtil.SPAIN);

		_mockHttpServletRequest.setParameter(
			"canonicalURL", RandomTestUtil.randomString());
		_mockHttpServletRequest.setParameter(
			"languageId", LocaleUtil.toLanguageId(LocaleUtil.SPAIN));

		Assert.assertEquals(
			canonicalURL,
			AnalyticsReportsInfoItemUtil.getCanonicalURL(
				_analyticsReportsInfoItemRegistry, _resourceRequest));
	}

	@Test
	public void testGetCanonicalURLWithMissingLayout() {
		_mockHttpServletRequest.setParameter(
			"classPK", String.valueOf(RandomTestUtil.randomLong()));

		Assert.assertThrows(
			NoSuchModelException.class,
			() -> AnalyticsReportsInfoItemUtil.getCanonicalURL(
				_analyticsReportsInfoItemRegistry, _resourceRequest));
	}

	@Test
	public void testGetCanonicalURLWithResourcePermission() throws Exception {
		Layout layout = _setUpLayout(_PLID);

		String canonicalURL = _setUpCanonicalURL(layout, LocaleUtil.US);

		_mockHttpServletRequest.setParameter(
			"languageId", LocaleUtil.toLanguageId(LocaleUtil.US));

		_setUpResourcePermission();

		Assert.assertEquals(
			canonicalURL,
			AnalyticsReportsInfoItemUtil.getCanonicalURL(
				_analyticsReportsInfoItemRegistry, _resourceRequest));
	}

	@Test
	public void testGetCanonicalURLWithResourcePermissionAndAnotherLayout() {
		_setUpLayout(RandomTestUtil.randomLong());

		_setUpResourcePermission();

		_assertPrincipalException();
	}

	@Test
	public void testGetCanonicalURLWithoutCanonicalURL() {
		Layout layout = _setUpLayout(RandomTestUtil.randomLong());

		Mockito.when(
			_analyticsReportsInfoItem.isShow(layout)
		).thenReturn(
			true
		);

		Assert.assertThrows(
			NoSuchModelException.class,
			() -> AnalyticsReportsInfoItemUtil.getCanonicalURL(
				_analyticsReportsInfoItemRegistry, _resourceRequest));
	}

	@Test
	public void testGetCanonicalURLWithoutUpdatePermission() {
		_setUpLayout(RandomTestUtil.randomLong());

		_assertPrincipalException();
	}

	private void _assertPrincipalException() {
		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> AnalyticsReportsInfoItemUtil.getCanonicalURL(
				_analyticsReportsInfoItemRegistry, _resourceRequest));

		Mockito.verify(
			_analyticsReportsInfoItem, Mockito.never()
		).getCanonicalURL(
			Mockito.any(), Mockito.any()
		);
	}

	private String _setUpCanonicalURL(Layout layout, Locale locale) {
		String canonicalURL = RandomTestUtil.randomString();

		Mockito.when(
			_analyticsReportsInfoItem.getCanonicalURL(layout, locale)
		).thenReturn(
			canonicalURL
		);

		return canonicalURL;
	}

	private Layout _setUpLayout(long plid) {
		Layout layout = Mockito.mock(Layout.class);

		Mockito.when(
			_analyticsReportsInfoItemObjectProvider.
				getAnalyticsReportsInfoItemObject(
					new InfoItemReference(Layout.class.getName(), plid))
		).thenReturn(
			layout
		);

		_mockHttpServletRequest.setParameter("classPK", String.valueOf(plid));

		return layout;
	}

	private void _setUpResourcePermission() {
		Mockito.when(
			_permissionChecker.hasPermission(
				_SCOPE_GROUP_ID, "com.liferay.blogs.model.BlogsEntry", "0",
				ActionKeys.UPDATE)
		).thenReturn(
			true
		);

		_portletPreferencesLocalServiceUtilMockedStatic.when(
			() -> PortletPreferencesLocalServiceUtil.dslQuery(Mockito.any())
		).thenReturn(
			Collections.singletonList(
				"com_liferay_blogs_web_portlet_BlogsPortlet")
		);
	}

	private static final long _PLID = RandomTestUtil.randomLong();

	private static final long _SCOPE_GROUP_ID = RandomTestUtil.randomLong();

	private final AnalyticsReportsInfoItem<Layout> _analyticsReportsInfoItem =
		Mockito.mock(AnalyticsReportsInfoItem.class);
	private final AnalyticsReportsInfoItemObjectProvider<Layout>
		_analyticsReportsInfoItemObjectProvider = Mockito.mock(
			AnalyticsReportsInfoItemObjectProvider.class);
	private MockedStatic<AnalyticsReportsInfoItemObjectProviderRegistryUtil>
		_analyticsReportsInfoItemObjectProviderRegistryUtilMockedStatic;
	private final AnalyticsReportsInfoItemRegistry
		_analyticsReportsInfoItemRegistry = Mockito.mock(
			AnalyticsReportsInfoItemRegistry.class);
	private final MockedStatic<FrameworkUtil> _frameworkUtilMockedStatic =
		Mockito.mockStatic(FrameworkUtil.class);
	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest();
	private PermissionChecker _originalPermissionChecker;
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final Portal _portal = Mockito.mock(Portal.class);
	private final MockedStatic<PortletPreferencesLocalServiceUtil>
		_portletPreferencesLocalServiceUtilMockedStatic = Mockito.mockStatic(
			PortletPreferencesLocalServiceUtil.class);
	private final ResourceRequest _resourceRequest = Mockito.mock(
		ResourceRequest.class);
	private final ThemeDisplay _themeDisplay = Mockito.mock(ThemeDisplay.class);

}