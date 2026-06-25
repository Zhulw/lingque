(function(){
  if(window.__lingqueFullInteractionFix) return;
  window.__lingqueFullInteractionFix=true;

  function clean(text){return (text||"").replace(/\s+/g,"").trim();}
  function firstNumber(text,fallback){var hit=(text||"").match(/[0-9,]+/);return hit?hit[0]:fallback;}
  function fieldHtml(field){
    var label='<label class="field"><span>'+field.label+'</span>';
    if(field.type==="checkbox") return '<label class="field" style="flex-direction:row;align-items:center;gap:8px"><input type="checkbox" '+(field.checked!==false?'checked':'')+' data-lq-remember style="width:auto"/><span>'+field.label+'</span></label>';
    if(field.type==="textarea") return label+'<textarea rows="4">'+(field.value||"")+'</textarea></label>';
    if(field.type==="select") return label+'<select>'+field.options.map(function(x){return '<option>'+x+'</option>';}).join("")+'</select></label>';
    return label+'<input value="'+(field.value||"")+'"/></label>';
  }
  var roleAccounts={
    "平台管理员":{account:"admin@lingquegeo.com",password:"LQadmin@2026",role:"platform-admin",label:"灵雀管理员",sub:"平台管理员"},
    "客户企业管理员":{account:"client@lingquegeo.com",password:"LQclient@2026",role:"client",label:"客户管理员",sub:"客户企业管理员"},
    "代理端账号":{account:"agent@lingquegeo.com",password:"LQagent@2026",role:"agent",label:"代理管理员",sub:"代理端账号"},
    "媒体运营":{account:"media@lingquegeo.com",password:"LQmedia@2026",role:"media-operator",label:"媒体运营",sub:"媒体运营"},
    "财务人员":{account:"finance@lingquegeo.com",password:"LQfinance@2026",role:"finance",label:"财务人员",sub:"财务人员"}
  };
  function savedLogin(){
    try{return JSON.parse(localStorage.getItem("lingque.saved.login")||"{}");}catch(e){return {};}
  }
  function applyRoleToPage(info){
    try{
      localStorage.setItem("lingque.portal.role",info.role||"client");
      localStorage.setItem("lingque.current.account",JSON.stringify(info));
    }catch(e){}
    document.querySelectorAll(".sidebar-user b").forEach(function(el){el.textContent=info.label||"灵雀管理员";});
    document.querySelectorAll(".sidebar-user small").forEach(function(el){el.textContent=info.sub||"企业管理员";});
    var avatar=document.querySelector(".sidebar-user .avatar");
    if(avatar) avatar.textContent=(info.label||"LQ").slice(0,2).toUpperCase();
    document.querySelectorAll('a[href="/workspace/suppliers/"]').forEach(function(link){
      var group=link.closest(".nav-group");
      if(info.role==="platform-admin"||info.role==="media-operator"){
        link.style.display="";
        if(group) group.style.display="";
      }else{
        link.style.display="none";
      }
    });
  }
  function openModal(action){
    if(document.querySelector(".modal-overlay")) return;
    var overlay=document.createElement("div");
    overlay.className="modal-overlay";
    var modal=document.createElement("div");
    modal.className="modal";
    modal.innerHTML='<div class="modal-head"><div><h2>'+action.title+'</h2><p>'+(action.desc||"")+'</p></div><button class="icon-btn" data-lq-close>×</button></div>'+
      '<div class="form-grid">'+(action.fields||[]).map(fieldHtml).join("")+'</div>'+
      '<div class="notice">这是测试版交互：正式接入后会写入 Java 后端、生成审计记录，并触发真实业务流程。</div>'+
      '<div class="modal-actions"><button class="btn btn-soft" data-lq-close>取消</button><button class="btn btn-primary" data-lq-done>'+(action.primary||"确认")+'</button></div>';
    document.body.appendChild(overlay);
    document.body.appendChild(modal);
    if(action.kind==="role-login"){
      var roleSelect=modal.querySelector("select");
      var inputs=modal.querySelectorAll("input");
      var accountInput=inputs[0];
      var passwordInput=inputs[1];
      function fill(roleName){
        var saved=savedLogin()[roleName];
        var info=saved||roleAccounts[roleName]||roleAccounts["客户企业管理员"];
        if(accountInput) accountInput.value=info.account||"";
        if(passwordInput) passwordInput.value=info.password||"";
      }
      if(roleSelect){
        fill(roleSelect.value);
        roleSelect.addEventListener("change",function(){fill(roleSelect.value);});
      }
    }
    function close(){overlay.remove();modal.remove();}
    overlay.addEventListener("click",close);
    modal.querySelectorAll("[data-lq-close]").forEach(function(btn){btn.addEventListener("click",close);});
    modal.querySelector("[data-lq-done]").addEventListener("click",function(){
      if(action.kind==="role-login"){
        var roleSelect=modal.querySelector("select");
        var inputs=modal.querySelectorAll("input");
        var roleName=roleSelect?roleSelect.value:"平台管理员";
        var base=roleAccounts[roleName]||roleAccounts["客户企业管理员"];
        var info=Object.assign({},base,{account:inputs[0]?inputs[0].value:base.account,password:inputs[1]?inputs[1].value:base.password});
        if(modal.querySelector("[data-lq-remember]")?.checked){
          var saved=savedLogin();
          saved[roleName]={account:info.account,password:info.password,role:info.role,label:info.label,sub:info.sub};
          try{localStorage.setItem("lingque.saved.login",JSON.stringify(saved));}catch(e){}
        }
        applyRoleToPage(info);
      }
      alert(action.done||"操作成功");
      close();
      if(action.redirect) location.href=action.redirect;
    });
  }
  function trialLoginAction(){
    return {
      title:"免费体验工作台登录",
      desc:"可直接使用系统生成的测试账号进入体验环境，数据为演示数据，不影响正式客户数据。",
      fields:[
        {label:"体验账号",value:"test@lingquegeo.com"},
        {label:"体验密码",value:"LQtest@2026"},
        {label:"体验角色",type:"select",options:["客户体验账号","内容运营体验","媒体投放体验"]},
        {label:"说明",type:"textarea",value:"点击“使用测试账号登录”后进入灵雀 GEO 工作台，可体验内容、媒体、发布、监测等模块。"}
      ],
      primary:"使用测试账号登录",
      done:"测试账号登录成功，即将进入工作台。",
      redirect:"/workspace/dashboard/"
    };
  }
  function workspaceLoginAction(){
    var saved=savedLogin();
    var first=saved["平台管理员"]||roleAccounts["平台管理员"];
    return {
      title:"进入工作台",
      desc:"请选择登录角色并输入账号密码。正式版会连接 Java 后端认证、角色权限和租户隔离。",
      fields:[
        {label:"登录角色",type:"select",options:["平台管理员","客户企业管理员","代理端账号","媒体运营","财务人员"]},
        {label:"账号",value:first.account},
        {label:"密码",value:first.password},
        {label:"记住该角色账号密码",type:"checkbox",checked:true},
        {label:"角色账号示例",type:"textarea",value:"管理员：admin@lingquegeo.com / LQadmin@2026\n客户：client@lingquegeo.com / LQclient@2026\n代理：agent@lingquegeo.com / LQagent@2026\n媒体：media@lingquegeo.com / LQmedia@2026\n财务：finance@lingquegeo.com / LQfinance@2026"}
      ],
      primary:"登录并进入工作台",
      done:"登录成功，即将进入工作台。",
      redirect:"/workspace/dashboard/",
      kind:"role-login"
    };
  }
  function iconClasses(button){
    return Array.prototype.slice.call(button.querySelectorAll("svg")).map(function(svg){return svg.getAttribute("class")||"";}).join(" ");
  }
  function actionForButton(button){
    var text=clean(button.textContent);
    var path=location.pathname;
    var title=button.getAttribute("title")||"";
    if(title.indexOf("通知")>=0) return {title:"通知中心",desc:"查看发布、余额、授权和系统运行提醒。",fields:[{label:"未读通知",type:"select",options:["2篇文章待复核","1个自媒体授权即将到期","余额低于预警值","供应商接口待配置"]},{label:"通知方式",type:"select",options:["站内通知 + 邮件","仅站内通知","站内通知 + 企业微信"]}],primary:"全部标记已读",done:"通知已标记为已读。"};
    if(title.indexOf("设置")>=0) return {title:"系统设置",desc:"配置工作台偏好、筛选默认值和提醒策略。",fields:[{label:"默认项目",type:"select",options:["灵雀数据科技","全部品牌项目"]},{label:"默认时间范围",type:"select",options:["近30天","近7天","本月","上月"]},{label:"列表密度",type:"select",options:["舒适","紧凑","宽松"]}],primary:"保存设置",done:"系统设置已保存。"};
    if(text==="查询") return {title:"查询筛选",desc:"按当前关键词、分类、状态和日期条件刷新列表。",fields:[{label:"关键词",value:"当前输入条件"},{label:"筛选范围",type:"select",options:["当前模块","全部数据","仅异常数据"]}],primary:"执行查询",done:"筛选结果已刷新。"};
    if(text==="重置") return {title:"重置筛选",desc:"清空当前页面筛选条件并恢复默认列表。",fields:[{label:"重置范围",type:"select",options:["仅当前页面","当前模块全部筛选","同时重置排序"]}],primary:"确认重置",done:"筛选条件已重置。"};
    if(text.indexOf("更多筛选")>=0) return {title:"更多筛选",desc:"展开高级条件，用于组合筛选媒体、文章、订单和监测数据。",fields:[{label:"地区/行业",value:"全部"},{label:"价格/评分区间",value:"不限"},{label:"风险状态",type:"select",options:["全部","仅正常","仅待处理","仅失败"]}],primary:"应用筛选",done:"高级筛选已应用。"};
    if(text.indexOf("批量删除")>=0) return {title:"批量删除确认",desc:"仅删除可删除的草稿或普通记录；扣费、审计和财务流水自动归档。",fields:[{label:"删除对象",value:"当前已勾选记录"},{label:"处理方式",type:"select",options:["移入归档","仅删除草稿","取消删除"]}],primary:"确认处理",done:"批量处理已完成。"};
    if(text==="上一页"||text==="下一页"||/^[0-9]+$/.test(text)) return {title:"分页跳转",desc:"切换当前列表页码。",fields:[{label:"目标页",value:text}],primary:"跳转",done:"列表页码已切换。"};
    var cls=iconClasses(button);
    if(cls.indexOf("lucide-eye")>=0) return {title:path.indexOf("/records")>=0?"查看发布详情":path.indexOf("/articles")>=0?"预览文章":"查看详情",desc:"打开当前记录的完整详情、审核结果、关联任务和操作日志。",fields:[{label:"详情范围",type:"select",options:["基础信息","审核与风控","操作日志","关联订单"]},{label:"当前对象",value:"当前行记录"}],primary:"打开详情",done:"详情已打开。"};
    if(cls.indexOf("lucide-pen")>=0||cls.indexOf("lucide-edit")>=0) return {title:path.indexOf("/articles")>=0?"编辑文章":"编辑记录",desc:"进入编辑弹窗，保存后保留版本记录和操作人。",fields:[{label:"编辑内容",type:"select",options:["标题与摘要","正文内容","标签与分类","审核备注"]},{label:"修改说明",value:"常规内容更新"}],primary:"保存修改",done:"修改已保存。"};
    if(cls.indexOf("lucide-send")>=0) return {title:"发布文章",desc:"选择媒体分类、发布方式和时间，提交前会再次执行内容审核。",fields:[{label:"发布方式",type:"select",options:["立即发布","定时发布","加入自动发布任务"]},{label:"媒体分类",type:"select",options:["付费官媒","第三方媒体","商业媒体","自媒体平台"]},{label:"计划时间",value:"今天 18:00"}],primary:"进入发布",done:"发布流程已创建。"};
    if(cls.indexOf("lucide-more-horizontal")>=0) return {title:"更多操作",desc:"对当前记录执行复制、归档、导出、重新审核等辅助操作。",fields:[{label:"操作类型",type:"select",options:["复制为新草稿","重新审核","导出记录","归档记录"]},{label:"备注",value:"由测试交互触发"}],primary:"确认操作",done:"操作已完成。"};
    if(cls.indexOf("lucide-refresh-cw")>=0) return {title:"重试任务",desc:"重新提交失败任务，并保留原失败原因和重试次数。",fields:[{label:"重试次数",value:"1"},{label:"失败原因",type:"select",options:["接口超时","授权异常","内容需修改","余额冻结失败"]}],primary:"开始重试",done:"任务已进入重试队列。"};
    if(cls.indexOf("lucide-external-link")>=0) return {title:"打开发布链接",desc:"查看媒体最终发布链接，支持复制给客户或加入交付报告。",fields:[{label:"链接状态",value:"已发布"},{label:"处理方式",type:"select",options:["新窗口打开","复制链接","加入交付报告"]}],primary:"打开链接",done:"发布链接已处理。"};
    return null;
  }
  function actionForLandingLink(link){
    var text=clean(link.textContent);
    var href=link.getAttribute("href")||"";
    if(text.indexOf("免费体验工作台")>=0) return trialLoginAction();
    if(text.indexOf("进入工作台")>=0) return workspaceLoginAction();
    if(location.pathname==="/" && href.indexOf("/workspace")>=0) return workspaceLoginAction();
    return null;
  }
  function actionForCard(card){
    var text=clean(card.textContent);
    if(card.matches(".summary-strip > div")||(/\/articles\//.test(location.pathname)&&/(全部文章|AI自动化|已审核|待复核)/.test(text))){
      var label=text.indexOf("AI自动化")>=0?"AI自动化文章":text.indexOf("已审核")>=0?"已审核文章":text.indexOf("待复核")>=0?"待复核文章":"全部文章";
      return {title:label,desc:"按该统计口径筛选内容工坊列表，并可继续查看文章、编辑、发布或重新审核。",fields:[{label:"统计口径",value:label},{label:"数量",value:firstNumber(text,"0")},{label:"后续动作",type:"select",options:["筛选列表","导出文章","批量发布","批量复核"]}],primary:"查看列表",done:"列表已按该口径筛选。"};
    }
    if(card.matches(".knowledge-list > div")){
      var names=["企业与品牌","产品与服务","客户案例","资质与证据","FAQ与术语"];
      var category=names.filter(function(x){return text.indexOf(x)>=0;})[0]||"品牌知识分类";
      return {title:category+"详情",desc:"查看该分类下的品牌事实、引用来源、更新时间和待完善项。",fields:[{label:"分类",value:category},{label:"条目数量",value:firstNumber(text,"0")},{label:"操作",type:"select",options:["查看条目","新增事实","上传资料","导出分类"]}],primary:"进入分类",done:"已进入该知识分类。"};
    }
    if(card.matches(".media-card")) return {title:"媒体资源详情",desc:"查看媒体报价、投稿要求、限制规则、案例和发布方式。",fields:[{label:"媒体",value:(card.querySelector("h3")||{}).textContent||"当前媒体"},{label:"操作",type:"select",options:["查看详情","立即投稿","加入组合投放","查看历史记录"]}],primary:"打开媒体详情",done:"媒体详情已打开。"};
    if(card.matches(".metric,.matrix > div,.platform-list > div,.competitor,.wallet-card,.donut")) return {title:"指标详情",desc:"查看该指标的计算口径、趋势、来源数据和归因记录。",fields:[{label:"指标",value:text.slice(0,32)||"当前指标"},{label:"时间范围",type:"select",options:["近7天","近30天","本月","自定义"]}],primary:"查看明细",done:"指标明细已打开。"};
    return null;
  }
  function installGlobalSearch(){
    var box=document.querySelector(".global-search");
    var input=box&&box.querySelector("input");
    if(!box||!input) return;
    function show(){
      if(box.querySelector(".lq-search-popover")) return;
      var pop=document.createElement("div");
      pop.className="panel global-search-popover lq-search-popover";
      pop.innerHTML='<div class="search-popover-head"><b>全局搜索</b><button class="text-btn" type="button">关闭</button></div><div class="search-result-list"><button type="button"><span class="badge mint">文章</span><span><b>2026 企业 GEO 优化实战指南</b><small>内容工坊 · 已审核</small></span>→</button><button type="button"><span class="badge mint">媒体</span><span><b>中国经营观察</b><small>媒体资源库 · 付费官媒</small></span>→</button><button type="button"><span class="badge mint">订单</span><span><b>LQ-260617-091</b><small>发布记录 · 发布成功</small></span>→</button></div><div class="notice">支持搜索文章、关键词、媒体、订单和知识库内容；按 Enter 可打开第一条结果。</div>';
      box.appendChild(pop);
      pop.querySelector(".text-btn").addEventListener("click",function(e){e.stopPropagation();pop.remove();});
      pop.querySelectorAll(".search-result-list button").forEach(function(btn){btn.addEventListener("click",function(){location.href="/workspace/articles/";});});
    }
    input.addEventListener("focus",show);
    input.addEventListener("input",show);
    input.addEventListener("keydown",function(e){if(e.key==="Enter") location.href="/workspace/articles/"; if(e.key==="Escape"){var p=box.querySelector(".lq-search-popover"); if(p) p.remove();}});
  }
  function installPointerHints(){
    if(document.getElementById("lq-interaction-hints")) return;
    var style=document.createElement("style");
    style.id="lq-interaction-hints";
    style.textContent=".summary-strip>div,.knowledge-list>div,.media-card,.metric,.matrix>div,.platform-list>div,.competitor,.wallet-card,.donut{cursor:pointer}.summary-strip>div:hover,.knowledge-list>div:hover,.matrix>div:hover,.platform-list>div:hover,.competitor:hover{background:#f8fbf8}.metric:hover,.wallet-card:hover,.donut:hover{filter:brightness(.995);box-shadow:var(--shadow)}";
    document.head.appendChild(style);
  }
  function installRememberedRole(){
    try{
      var current=JSON.parse(localStorage.getItem("lingque.current.account")||"null");
      if(current) applyRoleToPage(current);
    }catch(e){}
  }
  document.addEventListener("click",function(event){
    var target=event.target;
    if(!(target instanceof Element)) return;
    if(target.closest(".modal")) return;
    var link=target.closest("a");
    if(link){
      var linkAction=actionForLandingLink(link);
      if(linkAction){
        event.preventDefault();
        setTimeout(function(){openModal(linkAction);},20);
        return;
      }
    }
    var button=target.closest("button");
    if(button){
      var action=actionForButton(button);
      if(action) setTimeout(function(){openModal(action);},120);
      return;
    }
    if(target.closest("a,input,select,textarea")) return;
    var card=target.closest(".summary-strip > div,.knowledge-list > div,.media-card,.metric,.matrix > div,.platform-list > div,.competitor,.wallet-card,.donut");
    if(card){
      var cardAction=actionForCard(card);
      if(cardAction) setTimeout(function(){openModal(cardAction);},20);
    }
  },true);
  document.addEventListener("click",function(event){
    var target=event.target;
    if(!(target instanceof Element)) return;
    var button=target.closest("button");
    if(button && clean(button.textContent).indexOf("切换角色")>=0){
      event.preventDefault();
      event.stopImmediatePropagation();
      openModal(workspaceLoginAction());
    }
  },true);
  document.addEventListener("DOMContentLoaded",function(){installGlobalSearch();installPointerHints();installRememberedRole();});
  if(document.readyState!=="loading"){installGlobalSearch();installPointerHints();installRememberedRole();}
})();
