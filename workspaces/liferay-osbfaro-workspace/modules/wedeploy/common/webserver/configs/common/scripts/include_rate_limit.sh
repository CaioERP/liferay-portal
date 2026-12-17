#!/bin/bash

#
# The web server image includes conf.d inside the server block, but
# limit_req_zone is only valid in the http block.
#
# @author Caio Pinheiro
#

function include_rate_limit {
	local nginx_conf_file="${SERVICE_HOME_DIR}/nginx.conf"
	local rate_limit_include="include ${SERVICE_HOME_DIR}/rate_limit.conf;"

	if grep --fixed-strings --quiet "${rate_limit_include}" "${nginx_conf_file}"
	then
		return
	fi

	sed --in-place "s|^http {\$|&\n    ${rate_limit_include}|" "${nginx_conf_file}"

	if ! grep --fixed-strings --quiet "${rate_limit_include}" "${nginx_conf_file}"
	then
		echo "Unable to include rate_limit.conf in ${nginx_conf_file}."

		exit 1
	fi
}

include_rate_limit
