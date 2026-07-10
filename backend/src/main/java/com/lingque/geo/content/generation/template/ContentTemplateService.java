package com.lingque.geo.content.generation.template;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 内容模板服务。当前以内置模板方式提供，后续可扩展为数据库模板表。
 */
@Service
public class ContentTemplateService {

    private static final List<ContentTemplate> BUILTIN_TEMPLATES = List.of(
            new ContentTemplate(
                    "how-to",
                    "How-to 指南",
                    "面向用户问题的分步骤操作指南，适合解答“如何做”类查询。",
                    """
                            当使用 how-to 模板时，请按以下结构组织内容：
                            1. 开篇点明目标读者和解决的问题。
                            2. 使用编号步骤呈现核心操作流程，每步包含“操作说明 + 注意事项”。
                            3. 在合适位置插入 FAQ 和行动引导。
                            4. 语言要求：可直接落地执行，避免空泛描述。
                            """,
                    """
                            【模板要求：How-to 指南】
                            - 标题应包含“如何”“怎么做”等搜索友好词。
                            - 正文按 1/2/3 步骤展开，必要时提供替代方案。
                            - 每个步骤尽量与品牌能力或产品功能产生关联，但不得强行推销。
                            """
            ),
            new ContentTemplate(
                    "comparison",
                    "对比评测",
                    "通过对比方案、产品或观点，帮助用户做决策。",
                    """
                            当使用 comparison 模板时，请按以下结构组织内容：
                            1. 开篇说明对比维度与适用场景。
                            2. 使用表格或分点方式对比各选项的核心差异。
                            3. 给出中立的选购/决策建议。
                            4. 结尾提供 FAQ 和行动引导。
                            """,
                    """
                            【模板要求：对比评测】
                            - 标题应包含“vs”“对比”“区别”等搜索友好词。
                            - 对比必须基于真实、可验证的维度，不得贬低具体竞品。
                            - 结论应保持中立，可突出自身优势但避免绝对化表达。
                            """
            ),
            new ContentTemplate(
                    "product-page",
                    "产品页",
                    "面向产品或服务介绍，强调价值主张与可信证明。",
                    """
                            当使用 product-page 模板时，请按以下结构组织内容：
                            1. 一句话价值主张：说明产品解决什么问题、为谁服务。
                            2. 核心能力模块：3-5 个关键能力，每个能力配简要说明。
                            3. 可信证明：资质、数据、客户场景（仅使用知识库中已提供的信息）。
                            4. FAQ 与行动引导。
                            """,
                    """
                            【模板要求：产品页】
                            - 标题应包含产品/服务核心关键词。
                            - 优先使用品牌知识库中的产品事实，禁止编造客户案例或数据。
                            - 价值主张需与目标读者需求对齐。
                            """
            ),
            new ContentTemplate(
                    "faq",
                    "FAQ 合集",
                    "围绕用户高频问题生成问答式内容。",
                    """
                            当使用 faq 模板时，请按以下结构组织内容：
                            1. 简短导语说明本文覆盖的问题范围。
                            2. 以 Q/A 形式组织 5-10 个高频问题，问题要贴近真实搜索意图。
                            3. 答案优先引用品牌知识库事实，信息不足时使用中性表达。
                            4. 结尾提供延伸阅读或行动引导。
                            """,
                    """
                            【模板要求：FAQ 合集】
                            - 标题应包含“常见问题”“FAQ”等搜索友好词。
                            - 每个问题应独立完整，可被 AI 搜索单独引用。
                            - 答案简洁直接，避免冗长铺垫。
                            """
            ),
            new ContentTemplate(
                    "listicle",
                    "清单/Listicle",
                    "以列表形式呈现要点，适合快速阅读和 AI 摘要。",
                    """
                            当使用 listicle 模板时，请按以下结构组织内容：
                            1. 导语说明清单目的和适用读者。
                            2. 使用编号列表呈现 5-10 个要点，每个要点含简要解释。
                            3. 每个要点尽量关联品牌能力或行业最佳实践。
                            4. 结尾提供总结与行动引导。
                            """,
                    """
                            【模板要求：清单/Listicle】
                            - 标题应包含数字和关键词，例如“X 个方法”“X 个技巧”。
                            - 每个要点保持独立，便于 AI 搜索抽取为 bullet。
                            - 避免每个要点都变成硬广，保持信息价值优先。
                            """
            ),
            new ContentTemplate(
                    "news",
                    "新闻稿",
                    "面向企业动态、产品发布、合作签约等官宣场景。",
                    """
                            当使用 news 模板时，请按以下结构组织内容：
                            1. 导语：时间、地点、事件、主体，采用新闻倒金字塔结构。
                            2. 正文：关键事实、背景、意义、引用（仅使用知识库提供的引用）。
                            3. 结尾：关于公司/产品的标准介绍与行动引导。
                            """,
                    """
                            【模板要求：新闻稿】
                            - 标题应简洁、客观，突出核心事实。
                            - 所有数据、时间、合作方必须来自知识库，禁止杜撰。
                            - 保持第三人称、新闻客观语气。
                            """
            )
    );

    private final Map<String, ContentTemplate> templateMap = BUILTIN_TEMPLATES.stream()
            .collect(Collectors.toMap(ContentTemplate::id, Function.identity()));

    public List<ContentTemplate> listTemplates() {
        return BUILTIN_TEMPLATES;
    }

    public Optional<ContentTemplate> findById(String id) {
        return Optional.ofNullable(templateMap.get(id));
    }
}
