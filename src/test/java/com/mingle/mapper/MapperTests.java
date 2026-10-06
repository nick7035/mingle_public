package com.mingle.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import com.mingle.dto.ReportModerationHistory;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.ReportResponse;
import com.mingle.type.ReportReason;
import com.mingle.type.ReportSeverity;
import com.mingle.vo.FeedVO;

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration("file:src/main/webapp/WEB-INF/spring/test-context.xml")
public class MapperTests {
	@Autowired
	FeedMapper feedMapper;

	@Autowired
	ReportMapper reportMapper;

	@Autowired
	UserMapper userMapper;

	@Autowired
	SqlSessionFactory sqlSessionFactory;

	@Autowired
	DataSource dataSource;

	@Test
	@Transactional
	public void InsertTest() throws SQLException {
		// mingle_feeds.user_id에 FK(fk_feeds_user)가 있어 실제 있는 회원으로 넣는다 (트랜잭션이라 롤백된다)
		Integer userId = null;
		try (Connection connection = dataSource.getConnection();
				PreparedStatement statement = connection.prepareStatement(
						"SELECT MIN(id) FROM mingle_users");
				ResultSet result = statement.executeQuery()) {
			if (result.next()) {
				userId = result.getInt(1);
			}
		}
		assertNotNull(userId);

		FeedVO vo = new FeedVO();
		vo.setTitle("테스트제목");
		vo.setCategory("NORMAL");
		vo.setUserId(userId);
		vo.setContent("11");
		feedMapper.insertFeed(vo);
	}

	@Test
	public void reportSeverityFilterBuildsValidWhereClause() {
		Map<String, Object> parameters = new HashMap<>();
		parameters.put("status", "PENDING");
		parameters.put("severity", "LEVEL_1");
		parameters.put("offset", 0);
		parameters.put("size", 20);

		BoundSql boundSql = sqlSessionFactory.getConfiguration()
				.getMappedStatement("com.mingle.mapper.ReportMapper.selectReports")
				.getBoundSql(parameters);
		String sql = boundSql.getSql();

		assertTrue(sql.contains("WHERE 1 = 1"));
		assertTrue(sql.contains("AND r.status = ?"));
		assertTrue(sql.contains("AND r.reason_type IN ('ABUSE', 'SPAM')"));
	}

	@Test
	public void reportSeverityFiltersReturnOnlyMatchingReports() {
		for (ReportSeverity severity : ReportSeverity.values()) {
			List<ReportResponse> reports = reportMapper.selectReports(null, severity.name(), 0, 20);
			int count = reportMapper.countReports(null, severity.name());

			assertTrue(count >= reports.size());
			for (ReportResponse report : reports) {
				assertEquals(severity, report.getSeverity());
			}
		}
	}

	@Test
	public void reportCheckConstraintsAllowNewValues() throws SQLException {
		StringBuilder reasonChecks = new StringBuilder();
		StringBuilder targetChecks = new StringBuilder();
		StringBuilder unsupportedValues = new StringBuilder();

		try (Connection connection = dataSource.getConnection();
				PreparedStatement statement = connection.prepareStatement(
						"SELECT search_condition FROM user_constraints "
						+ "WHERE table_name = 'MINGLE_REPORTS' AND constraint_type = 'C'");
				ResultSet results = statement.executeQuery()) {
			while (results.next()) {
				String condition = results.getString(1);
				if (condition == null) {
					continue;
				}
				String normalized = condition.toUpperCase();
				if (normalized.contains("REASON_TYPE") && normalized.matches("(?s).*\\bIN\\s*\\(.*")) {
					reasonChecks.append(normalized);
				}
				if (normalized.contains("TARGET_TYPE") && normalized.matches("(?s).*\\bIN\\s*\\(.*")) {
					targetChecks.append(normalized);
				}
			}
		}

		for (ReportReason reason : ReportReason.values()) {
			if (reasonChecks.length() > 0 && reasonChecks.indexOf("'" + reason.name() + "'") < 0) {
				unsupportedValues.append("reason_type excludes ").append(reason.name()).append("; ");
			}
		}
		for (String targetType : new String[] { "USER", "MESSAGE", "FEED", "COMMENT" }) {
			if (targetChecks.length() > 0 && targetChecks.indexOf("'" + targetType + "'") < 0) {
				unsupportedValues.append("target_type excludes ").append(targetType).append("; ");
			}
		}
		assertTrue(unsupportedValues + "reason checks=" + reasonChecks + "; target checks=" + targetChecks,
				unsupportedValues.length() == 0);
	}

	@Test
	public void reportReasonColumnCommentListsAllCodes() throws SQLException {
		String comment = null;
		try (Connection connection = dataSource.getConnection();
				PreparedStatement statement = connection.prepareStatement(
						"SELECT comments FROM user_col_comments "
						+ "WHERE table_name = 'MINGLE_REPORTS' AND column_name = 'REASON_TYPE'");
				ResultSet result = statement.executeQuery()) {
			if (result.next()) {
				comment = result.getString("comments");
			}
		}

		assertNotNull(comment);
		for (ReportReason reason : ReportReason.values()) {
			assertTrue("reason_type comment excludes " + reason.name(), comment.contains(reason.name()));
		}
	}

	@Test
	public void reportModerationHistoryCanBeRead() throws SQLException {
		Integer userId = null;
		try (Connection connection = dataSource.getConnection();
				PreparedStatement statement = connection.prepareStatement(
						"SELECT id FROM mingle_users WHERE ROWNUM = 1");
				ResultSet result = statement.executeQuery()) {
			if (result.next()) {
				userId = result.getInt("id");
			}
		}

		assertNotNull(userId);
		ReportModerationHistory history = userMapper.selectReportModerationHistoryForUpdate(userId);
		assertNotNull(history);
    }

	@Test
	public void reportModerationResetOnlyTargetsThreeMonthCleanAccounts() {
		BoundSql boundSql = sqlSessionFactory.getConfiguration()
				.getMappedStatement("com.mingle.mapper.UserMapper.resetExpiredReportModerationHistory")
				.getBoundSql(new HashMap<String, Object>());
		String sql = boundSql.getSql();

		assertTrue(sql.contains("ADD_MONTHS(SYSDATE, -3)"));
		assertTrue(sql.contains("suspended_until IS NOT NULL"));
		assertTrue(sql.contains("suspended_until IS NULL"));
	}
}
